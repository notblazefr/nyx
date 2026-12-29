package com.nyx.assistant.core

import android.content.Context
import com.nyx.assistant.command.CommandEngine
import com.nyx.assistant.command.DefaultCommandParser
import com.nyx.assistant.command.createDefaultCommandRegistry
import com.nyx.assistant.platform.battery.AndroidBatteryLevelProvider
import com.nyx.assistant.voice.recognition.AndroidSpeechRecognitionClient
import com.nyx.assistant.voice.speech.AndroidSpeechOutputClient
import kotlinx.coroutines.CoroutineScope

/**
 * Creates a fully wired Android assistant runtime for the UI layer.
 *
 * The returned controller owns its child coroutine scope and must be released
 * by the UI owner when its lifecycle ends. Microphone permission requests
 * remain the UI owner's responsibility.
 */
class AndroidAssistantRuntimeFactory(
    context: Context
) {
    private val appContext = context.applicationContext

    fun create(scope: CoroutineScope): AssistantRuntimeController {
        val commandEngine = CommandEngine(
            parser = DefaultCommandParser(),
            registry = createDefaultCommandRegistry(
                batteryLevelProvider = AndroidBatteryLevelProvider(appContext)
            )
        )

        return AssistantRuntimeController(
            scope = scope,
            speechRecognition = AndroidSpeechRecognitionClient(appContext),
            speechOutput = AndroidSpeechOutputClient(appContext),
            commandEngine = commandEngine
        )
    }
}
