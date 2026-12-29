"""Tests for provider endpoint URL and public-address policy."""

import ipaddress
import socket

import pytest

from app.providers.endpoint_security import (
    UnsafeProviderEndpoint,
    validate_provider_base_url,
)


def public_resolver(host, port, *, family, type):
    return [
        (
            socket.AF_INET,
            socket.SOCK_STREAM,
            6,
            "",
            ("93.184.216.34", port),
        )
    ]


@pytest.mark.parametrize(
    "url",
    [
        "http://provider.example/v1",
        "https://user:pass@provider.example/v1",
        "https://provider.example/v1?token=secret",
        "https://provider.example/v1#fragment",
        "https://provider.example:8443/v1",
        "https://localhost/v1",
        "https://service.local/v1",
        "https://127.0.0.1/v1",
        "https://[::1]/v1",
        "https://169.254.169.254/latest",
        "https://10.0.0.8/v1",
    ],
)
def test_rejects_unsafe_provider_endpoint_urls(url):
    with pytest.raises(UnsafeProviderEndpoint):
        validate_provider_base_url(url, production=True, resolver=public_resolver)


def test_normalizes_valid_public_https_endpoint():
    result = validate_provider_base_url(
        "  https://provider.example/v1/  ",
        production=True,
        resolver=public_resolver,
    )

    assert result == "https://provider.example/v1"


def test_rejects_hostname_with_private_dns_answer():
    def private_resolver(host, port, *, family, type):
        return [
            (
                socket.AF_INET,
                socket.SOCK_STREAM,
                6,
                "",
                ("127.0.0.1", port),
            )
        ]

    with pytest.raises(UnsafeProviderEndpoint):
        validate_provider_base_url(
            "https://provider.example/v1",
            production=True,
            resolver=private_resolver,
        )


def test_rejects_hostname_with_mixed_public_and_private_answers():
    def mixed_resolver(host, port, *, family, type):
        return public_resolver(host, port, family=family, type=type) + [
            (
                socket.AF_INET,
                socket.SOCK_STREAM,
                6,
                "",
                ("10.0.0.2", port),
            )
        ]

    with pytest.raises(UnsafeProviderEndpoint):
        validate_provider_base_url(
            "https://provider.example/v1",
            production=True,
            resolver=mixed_resolver,
        )


def test_rejects_unresolvable_hostname():
    def failed_resolver(host, port, *, family, type):
        raise socket.gaierror("not found")

    with pytest.raises(UnsafeProviderEndpoint):
        validate_provider_base_url(
            "https://provider.example/v1",
            production=True,
            resolver=failed_resolver,
        )
