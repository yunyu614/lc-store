package com.lcstore.app.domain.exception

class AppNotListedException(serverMessage: String = "") :
    RuntimeException(serverMessage.takeIf { it.isNotBlank() })
