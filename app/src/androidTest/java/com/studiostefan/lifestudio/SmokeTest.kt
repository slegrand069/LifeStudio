package com.studiostefan.lifestudio
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Test
import org.junit.runner.RunWith
import org.junit.Assert.assertNotNull
@RunWith(AndroidJUnit4::class) class SmokeTest { @Test fun appContextAvailable(){assertNotNull(androidx.test.platform.app.InstrumentationRegistry.getInstrumentation().targetContext)} }