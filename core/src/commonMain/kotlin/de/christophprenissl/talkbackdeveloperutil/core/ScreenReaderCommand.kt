package de.christophprenissl.talkbackdeveloperutil.core

enum class Direction { Up, Down, Left, Right }

sealed interface ScreenReaderCommand {
    data object Next : ScreenReaderCommand
    data object Previous : ScreenReaderCommand
    data object Activate : ScreenReaderCommand
    data object Back : ScreenReaderCommand
    data object Home : ScreenReaderCommand
    data class Scroll(val direction: Direction) : ScreenReaderCommand
    data class TouchExplore(val x: Int, val y: Int) : ScreenReaderCommand
    data class TypeText(val text: String) : ScreenReaderCommand
}
