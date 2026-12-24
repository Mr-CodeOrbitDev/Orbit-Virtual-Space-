package com.virtualspace.media

object NativeBridge {
    init { System.loadLibrary("virtualspace_renderer") }
    external fun glVersion(): String
}
