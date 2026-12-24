package com.example.game

import com.example.core.StoryFrame
import com.example.core.VoiceSpeaker

object StoryScript {
    val frames: List<StoryFrame> = listOf(
        // 0. Peaceful room at 10 PM, Luis sleeping under blue quilt
        StoryFrame(
            index = 0,
            speaker = VoiceSpeaker.NARRATOR,
            durationSec = 4.6f,
            camPosX = 0.25f, camPosY = 1.65f, camPosZ = 2.45f,
            lookAtX = 1.9f, lookAtY = 0.85f, lookAtZ = -1.1f,
            doorOpen = 0.0f, monsterVisible = 0.0f,
            shadowWallPos = 0.82f, shadowEmerge = 0.05f,
            lampLevel = 0.06f, timeOfNight = 0.0f,
        ),
        // 1. Slow pan to bedroom door cracking open, Monster eyes glowing in hall
        StoryFrame(
            index = 1,
            speaker = VoiceSpeaker.NARRATOR,
            durationSec = 5.0f,
            camPosX = -0.35f, camPosY = 1.48f, camPosZ = 0.45f,
            lookAtX = -1.25f, lookAtY = 1.38f, lookAtZ = -4.2f,
            doorOpen = 0.62f, monsterVisible = 0.9f,
            shadowWallPos = 0.35f, shadowEmerge = 0.1f,
            lampLevel = 0.02f, timeOfNight = 0.04f,
        ),
        // 2. Dramatic look at Sombra emerging from the back wall with cyan aura
        StoryFrame(
            index = 2,
            speaker = VoiceSpeaker.SOMBRA,
            durationSec = 5.0f,
            camPosX = 0.55f, camPosY = 1.45f, camPosZ = -0.45f,
            lookAtX = 1.35f, lookAtY = 1.32f, lookAtZ = -3.45f,
            doorOpen = 0.45f, monsterVisible = 0.5f,
            shadowWallPos = 0.55f, shadowEmerge = 0.92f,
            lampLevel = 0.05f, timeOfNight = 0.06f,
        ),
        // 3. Close view on Luis & nightstand lamp turning warmly amber
        StoryFrame(
            index = 3,
            speaker = VoiceSpeaker.LUIS,
            durationSec = 4.5f,
            camPosX = 0.75f, camPosY = 1.38f, camPosZ = 0.25f,
            lookAtX = 2.45f, lookAtY = 0.92f, lookAtZ = -1.75f,
            doorOpen = 0.2f, monsterVisible = 0.2f,
            shadowWallPos = 0.88f, shadowEmerge = 0.75f,
            lampLevel = 0.85f, timeOfNight = 0.08f,
        ),
        // 4. Wide sunrise hero shot from 10PM into golden dawn
        StoryFrame(
            index = 4,
            speaker = VoiceSpeaker.NARRATOR,
            durationSec = 5.2f,
            camPosX = -0.5f, camPosY = 1.72f, camPosZ = 2.65f,
            lookAtX = 0.35f, lookAtY = 1.05f, lookAtZ = -1.8f,
            doorOpen = 0.0f, monsterVisible = 0.0f,
            shadowWallPos = 0.74f, shadowEmerge = 0.4f,
            lampLevel = 0.45f, timeOfNight = 0.95f,
        ),
    )
}
