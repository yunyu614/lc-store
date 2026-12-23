package com.lcstore.app.data.remote.coolapk

import org.mindrot.jbcrypt.BCrypt

internal fun coolapkBcrypt(value: String, salt: String): String = BCrypt.hashpw(value, salt)
