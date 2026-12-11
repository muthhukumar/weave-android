package com.muthukumar.weave

public class WeaveMotion {
    @WeaveMotionApi("enter")
    public fun <T> enter(): Spec<T> = TODO()

    @WeaveMotionApi("pulse")
    public fun pulse(): Spec<Float> = TODO()

    @WeaveMotionApi("ambientLoop")
    internal fun ambientLoop(): Spec<Float> = TODO()

    @WeaveMotionApi("ghost")
    public fun ghost(): Spec<Float> = TODO()

    public fun unlabelled(): Spec<Float> = TODO()
}
