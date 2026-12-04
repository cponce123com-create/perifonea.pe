package pe.perifonea.app

import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import pe.perifonea.model.Project

class ProjectHomeCardTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun resumesDisplayedProjectAndOffersCreationAfterRemoval() {
        val current = mutableStateOf<Project?>(Project("primero", "Primer spot"))
        val second = Project("segundo", "Segundo spot")
        var resumed: Project? = null
        var created = 0
        compose.setContent {
            ProjectHomeCard(current.value, onCreate = { created++ }, onResume = { resumed = it })
        }
        compose.runOnIdle { current.value = second }
        compose.onNodeWithText(second.title).assertIsDisplayed()
        compose.onNodeWithText("Abrir en el estudio").performClick()
        compose.runOnIdle {
            assertEquals(second, resumed)
            current.value = null
        }
        compose.onNodeWithText("Abrir en el estudio").assertDoesNotExist()
        compose.onNodeWithText("Crear nuevo spot").performClick()
        compose.runOnIdle { assertEquals(1, created) }
    }
}
