"""Validation policy for externally configured provider endpoints.

This module rejects obvious SSRF targets before a provider client is built.
DNS validation is not a substitute for network-level egress enforcement: the
runtime must also prevent connections to non-public address ranges and must
not follow redirects to unvalidated destinations.
"""

from __future__ import annotations

import ipaddress
import socket
from collections.abc import Callable
from urllib.parse import urlsplit


class UnsafeProviderEndpoint(ValueError):
    """The configured provider endpoint violates outbound URL policy."""


Resolver = Callable[..., list[tuple]]


_BLOCKED_SUFFIXES = (
    ".localhost",
    ".local",
    ".internal",
    ".test",
    ".invalid",
    ".example",
)


def _resolve_addresses(hostname: str, port: int) -> set[ipaddress.IPv4Address | ipaddress.IPv6Address]:
    try:
        records = socket.getaddrinfo(
            hostname,
            port,
            family=socket.AF_UNSPEC,
            type=socket.SOCK_STREAM,
        )
    except OSError as exc:
        raise UnsafeProviderEndpoint("provider endpoint hostname could not be resolved") from exc

    addresses: set[ipaddress.IPv4Address | ipaddress.IPv6Address] = set()
    for record in records:
        try:
            addresses.add(ipaddress.ip_address(record[4][0].split("%", 1)[0]))
        except (ValueError, IndexError, TypeError):
            raise UnsafeProviderEndpoint("provider endpoint returned an invalid address") from None

    if not addresses:
        raise UnsafeProviderEndpoint("provider endpoint did not resolve to an address")
    return addresses


def validate_provider_base_url(
    value: str,
    *,
    production: bool,
    resolver: Resolver | None = None,
) -> str:
    """Return a normalized HTTPS provider base URL after public-address checks.

    Only the standard HTTPS port is accepted. Userinfo, query strings,
    fragments, local names, and any DNS answer that is not globally routable
    are rejected. The caller must still enforce equivalent egress restrictions
    at the network layer to close DNS-rebinding and time-of-check/time-of-use
    gaps.
    """
    resolver = resolver or socket.getaddrinfo
    if not isinstance(value, str) or not value.strip():
        raise UnsafeProviderEndpoint("provider endpoint is empty")

    raw = value.strip()
    try:
        parsed = urlsplit(raw)
        hostname = parsed.hostname
        port = parsed.port
    except ValueError:
        raise UnsafeProviderEndpoint("provider endpoint URL is invalid") from None

    if parsed.scheme.lower() != "https":
        raise UnsafeProviderEndpoint("provider endpoints must use HTTPS")
    if not hostname or parsed.username is not None or parsed.password is not None:
        raise UnsafeProviderEndpoint("provider endpoint authority is invalid")
    if parsed.query or parsed.fragment:
        raise UnsafeProviderEndpoint("provider endpoint must not contain a query or fragment")
    if port not in (None, 443):
        raise UnsafeProviderEndpoint("provider endpoint must use the standard HTTPS port")

    host = hostname.rstrip(".").lower()
    if not host or host == "localhost" or host.endswith(_BLOCKED_SUFFIXES):
        raise UnsafeProviderEndpoint("provider endpoint hostname is not allowed")

    try:
        literal = ipaddress.ip_address(host)
    except ValueError:
        literal = None

    if literal is not None:
        addresses = {literal}
    else:
        try:
            records = resolver(host, 443, family=socket.AF_UNSPEC, type=socket.SOCK_STREAM)
        except OSError as exc:
            raise UnsafeProviderEndpoint("provider endpoint hostname could not be resolved") from exc

        addresses: set[ipaddress.IPv4Address | ipaddress.IPv6Address] = set()
        for record in records:
            try:
                addresses.add(ipaddress.ip_address(record[4][0].split("%", 1)[0]))
            except (ValueError, IndexError, TypeError):
                raise UnsafeProviderEndpoint("provider endpoint returned an invalid address") from None
        if not addresses:
            raise UnsafeProviderEndpoint("provider endpoint did not resolve to an address")

    if any(not address.is_global for address in addresses):
        raise UnsafeProviderEndpoint("provider endpoint resolves to a non-public address")

    # Production and development both require HTTPS; production is explicit
    # here to keep the policy intent visible at the call site.
    if production and parsed.scheme.lower() != "https":
        raise UnsafeProviderEndpoint("production provider endpoints must use HTTPS")

    netloc = host
    if isinstance(literal, ipaddress.IPv6Address):
        netloc = f"[{host}]"
    path = parsed.path.rstrip("/")
    return f"https://{netloc}{path}"
