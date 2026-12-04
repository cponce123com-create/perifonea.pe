package pe.perifonea.app

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import pe.perifonea.model.Project

@Suppress("FunctionNaming", "ktlint:standard:function-naming")
@Composable
internal fun ProjectHomeCard(
    project: Project?,
    onCreate: () -> Unit,
    onResume: (Project) -> Unit,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
    ) {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            if (project != null) {
                Text(stringResource(R.string.resume_project), style = MaterialTheme.typography.labelLarge)
            }
            Text(
                project?.title ?: stringResource(R.string.first_project),
                style = MaterialTheme.typography.headlineSmall,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            if (project == null) {
                Text(stringResource(R.string.first_project_hint))
                Button(onClick = onCreate) { Text(stringResource(R.string.main_crear_nuevo_spot)) }
            } else {
                Text(stringResource(R.string.main_target, project.durationSeconds))
                Button(onClick = { onResume(project) }) { Text(stringResource(R.string.open_studio)) }
                TextButton(onClick = onCreate) { Text(stringResource(R.string.main_crear_nuevo_spot)) }
            }
        }
    }
}
