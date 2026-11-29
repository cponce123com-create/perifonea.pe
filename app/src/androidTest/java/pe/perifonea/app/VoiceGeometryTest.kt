package pe.perifonea.app
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.assertIsDisplayed
import org.junit.Rule
import org.junit.Test
import org.junit.Assert.assertEquals

class VoiceGeometryTest{
    @get:Rule val compose=createComposeRule()
    @Test fun actionsRemainReachableAt280DpAndLargeFont(){
        var action=""
        compose.setContent{
            val density=LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density,1.5f)){
                MaterialTheme{
                    Column(Modifier.width(280.dp).height(420.dp).verticalScroll(rememberScrollState())){
                        NeuralVoicePanel(setOf(NeuralVoice.ALD),null,false,null,"",
                            {action="download "+it.name},{action="select "+it.name},{action="remove "+it.name},{})
                    }
                }
            }
        }
        compose.onNodeWithTag("voice_select_ALD").performScrollTo().assertIsDisplayed().performClick()
        compose.runOnIdle{assertEquals("select ALD",action)}
        compose.onNodeWithTag("voice_download_DANIELA").performScrollTo().assertIsDisplayed().performClick()
        compose.runOnIdle{assertEquals("download DANIELA",action)}
        compose.onNodeWithTag("voice_remove_ALD").performScrollTo().assertIsDisplayed().performClick()
        compose.runOnIdle{assertEquals("remove ALD",action)}
    }
}
