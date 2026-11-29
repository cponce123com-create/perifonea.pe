package pe.perifonea.app
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import org.junit.Rule
import org.junit.Test

class HomeNavigationTest{
    @get:Rule val compose=createAndroidComposeRule<MainActivity>()
    @Test fun demoPopulatesCommercialBrief(){
        compose.onNodeWithText("Probar ejemplo de spot").performClick()
        compose.onNodeWithText("Marcianos Gómez",substring=false).assertExists()
        compose.onNodeWithText("Guardar proyecto").assertExists()
    }
}
