package com.nexus.fieldterminal.core

enum class CheckState { OK, WARNING, ERROR, UNAVAILABLE }

data class CheckResult(val module: String, val state: CheckState, val detail: String)
