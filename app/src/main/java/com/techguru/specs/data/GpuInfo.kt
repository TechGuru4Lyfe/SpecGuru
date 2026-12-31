package com.techguru.specs.data

import android.opengl.EGL14
import android.opengl.EGLConfig
import android.opengl.GLES20

/**
 * Reads GPU vendor/renderer/version via a throwaway EGL pbuffer context.
 * Needs no surface or permission; fast enough to call on demand.
 */
object GpuInfo {
    data class Gpu(val vendor: String, val renderer: String, val version: String)

    fun query(): Gpu? {
        val dpy = EGL14.eglGetDisplay(EGL14.EGL_DEFAULT_DISPLAY)
        if (dpy == EGL14.EGL_NO_DISPLAY) return null
        val ver = IntArray(2)
        if (!EGL14.eglInitialize(dpy, ver, 0, ver, 1)) return null
        try {
            val cfgAttribs = intArrayOf(
                EGL14.EGL_RENDERABLE_TYPE, EGL14.EGL_OPENGL_ES2_BIT,
                EGL14.EGL_SURFACE_TYPE, EGL14.EGL_PBUFFER_BIT,
                EGL14.EGL_NONE,
            )
            val cfgs = arrayOfNulls<EGLConfig>(1)
            val num = IntArray(1)
            if (!EGL14.eglChooseConfig(dpy, cfgAttribs, 0, cfgs, 0, 1, num, 0) || num[0] == 0) return null
            val ctxAttribs = intArrayOf(EGL14.EGL_CONTEXT_CLIENT_VERSION, 2, EGL14.EGL_NONE)
            val ctx = EGL14.eglCreateContext(dpy, cfgs[0], EGL14.EGL_NO_CONTEXT, ctxAttribs, 0)
            val surfAttribs = intArrayOf(EGL14.EGL_WIDTH, 1, EGL14.EGL_HEIGHT, 1, EGL14.EGL_NONE)
            val surf = EGL14.eglCreatePbufferSurface(dpy, cfgs[0], surfAttribs, 0)
            if (!EGL14.eglMakeCurrent(dpy, surf, surf, ctx)) return null
            val gpu = Gpu(
                vendor = GLES20.glGetString(GLES20.GL_VENDOR) ?: "—",
                renderer = GLES20.glGetString(GLES20.GL_RENDERER) ?: "—",
                version = GLES20.glGetString(GLES20.GL_VERSION) ?: "—",
            )
            EGL14.eglMakeCurrent(dpy, EGL14.EGL_NO_SURFACE, EGL14.EGL_NO_SURFACE, EGL14.EGL_NO_CONTEXT)
            EGL14.eglDestroySurface(dpy, surf)
            EGL14.eglDestroyContext(dpy, ctx)
            return gpu
        } finally {
            EGL14.eglTerminate(dpy)
        }
    }
}
