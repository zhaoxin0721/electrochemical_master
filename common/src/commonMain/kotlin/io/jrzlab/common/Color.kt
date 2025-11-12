package io.jrzlab.common

import androidx.compose.material.Colors
import androidx.compose.ui.graphics.Color


public val Green = Color(102, 148, 98)
public val GreenDark = Color(63, 91, 60)
public val BlackDark = Color(27, 29, 31)
public val Red =  Color(237, 106, 95)
public val Yellow = Color(245, 192, 80)
public val YellowDark = Color(196, 154, 65)
public val Blue = Color(54, 103, 197)
public val BlueLight = Color(98, 138, 217)
public val GrayDark = Color(0xff1a1d1f)
public val Gray = Color(0x40232323)
public val GrayLight = Color(0xff818181)
public val GrayLightBG = Color(72, 74, 78)
public val WhiteFont = Color(0xffcecece)
public val WhiteBorder = Color(0xff8e8e8e)

fun themeColors(
    primary: Color = Color(0xFFBB86FC),
    primaryVariant: Color = Color(0xFF3700B3),
    secondary: Color = Color(0xFF03DAC6),
    secondaryVariant: Color = secondary,
    background: Color = Color(0xff1a1d1f),
    surface: Color = Color(0xFF2D3136),
    error: Color = Color(0xffcf6679),
    onPrimary: Color = Color.Black,
    onSecondary: Color = Color.Black,
    onBackground: Color = Color.White,
    onSurface: Color = Color.White,
    onError: Color = Color.Black,
): Colors = Colors(
    primary,
    primaryVariant,
    secondary,
    secondaryVariant,
    background,
    surface,
    error,
    onPrimary,
    onSecondary,
    onBackground,
    onSurface,
    onError,
    false
)
