package pe.perifonea.app

import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrElse
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performClick
import androidx.compose.ui.text.AnnotatedString
import org.junit.Rule
import org.junit.Test

class HomeNavigationTest{
    @get:Rule val compose=createAndroidComposeRule<MainActivity>()
    @Test fun demoPopulatesCommercialBrief(){
        // The demo is below the fold on compact phones. Scroll before tapping.
        compose.onNodeWithTag("demo_spot").performScrollTo().assertIsDisplayed().performClick()
        compose.waitForIdle()
        compose.onNodeWithTag("brief_business").performScrollTo().assertIsDisplayed()
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.EditableText, AnnotatedString("Marcianos Gómez")))
        compose.onNodeWithTag("brief_offer").performScrollTo().assertIsDisplayed()
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.EditableText, AnnotatedString("Marcianos gourmet de fruta a S/ 2.50")))
        compose.onNodeWithTag("brief_script").performScrollTo()
            .assert(SemanticsMatcher("Generated script contains business and price"){ node ->
                val value=node.config.getOrElse(SemanticsProperties.EditableText){AnnotatedString("")}.text
                value.contains("Marcianos Gómez") && value.contains("S/ 2.50")
            })
        compose.onNodeWithTag("brief_save").performScrollTo().assertIsDisplayed().assertIsEnabled()
    }
}
