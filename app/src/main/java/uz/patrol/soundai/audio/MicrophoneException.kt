package uz.patrol.soundai.audio

import uz.patrol.soundai.domain.model.MonitorError

class MicrophoneException(val error: MonitorError, cause: Throwable? = null) :
    Exception("Microphone error: $error", cause)
