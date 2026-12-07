package com.studiostefan.lifestudio.core.designsystem

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.studiostefan.lifestudio.R
import com.studiostefan.lifestudio.core.data.ThemeChoice

private val Blue=Color(0xFF476B91); private val BlueDark=Color(0xFF94B7DB)
private val Inter = FontFamily(Font(R.font.inter_variable,FontWeight.W100),Font(R.font.inter_variable,FontWeight.W400),Font(R.font.inter_variable,FontWeight.W500),Font(R.font.inter_variable,FontWeight.W600),Font(R.font.inter_variable,FontWeight.W700))
private val Light=lightColorScheme(primary=Blue,onPrimary=Color.White,secondary=Color(0xFFDCE7F2),background=Color(0xFFF5F7FA),surface=Color.White,onBackground=Color(0xFF243447),onSurface=Color(0xFF243447),outline=Color(0xFFE0E6ED))
private val Dark=darkColorScheme(primary=BlueDark,onPrimary=Color(0xFF141C26),secondary=Color(0xFF30465E),background=Color(0xFF141C26),surface=Color(0xFF1E2A38),onBackground=Color(0xFFE5EDF5),onSurface=Color(0xFFE5EDF5),outline=Color(0xFF344658))
@Composable fun LifeStudioTheme(choice:ThemeChoice,content:@Composable ()->Unit){
 val dark=when(choice){ThemeChoice.LIGHT->false;ThemeChoice.DARK->true;ThemeChoice.SYSTEM->isSystemInDarkTheme()}
 val scheme=if(dark)Dark else Light
 MaterialTheme(colorScheme=scheme,typography=MaterialTheme.typography.copy(
  headlineLarge=TextStyle(fontFamily=Inter,fontWeight=FontWeight.SemiBold,fontSize=32.sp,lineHeight=40.sp),
  titleLarge=TextStyle(fontFamily=Inter,fontWeight=FontWeight.SemiBold,fontSize=22.sp,lineHeight=28.sp),
  titleMedium=TextStyle(fontFamily=Inter,fontWeight=FontWeight.SemiBold,fontSize=17.sp,lineHeight=24.sp),
  bodyLarge=TextStyle(fontFamily=Inter,fontWeight=FontWeight.Medium,fontSize=15.sp,lineHeight=20.sp),
  bodyMedium=TextStyle(fontFamily=Inter,fontWeight=FontWeight.Normal,fontSize=14.sp,lineHeight=20.sp),
  bodySmall=TextStyle(fontFamily=Inter,fontWeight=FontWeight.Normal,fontSize=12.sp,lineHeight=16.sp)
 ),content=content)
}