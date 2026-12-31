package `in`.bluetext.dualcalculator.ui

import androidx.compose.runtime.Composable

@Composable
internal fun CalcHostDialogs(
    showSessionDialog: Boolean,
    renameText: String,
    canDeleteSession: Boolean,
    onRenameTextChange: (String) -> Unit,
    onConfirmRename: () -> Unit,
    onDeleteSession: () -> Unit,
    onDismissSession: () -> Unit,
    showAddVarDialog: Boolean,
    newVarName: String,
    newVarValue: String,
    onNewVarNameChange: (String) -> Unit,
    onNewVarValueChange: (String) -> Unit,
    onSaveVariable: () -> Unit,
    onDismissAddVar: () -> Unit,
    showVariablesDialog: Boolean,
    variables: List<Pair<String, String>>,
    isStoreMode: Boolean,
    onSelectVariable: (String) -> Unit,
    onToggleStoreMode: () -> Unit,
    onDismissVariables: () -> Unit
) {
    if (showSessionDialog) {
        ManageSessionDialog(
            renameText = renameText,
            canDelete = canDeleteSession,
            onRenameTextChange = onRenameTextChange,
            onConfirmRename = onConfirmRename,
            onDelete = onDeleteSession,
            onDismiss = onDismissSession
        )
    }
    if (showAddVarDialog) {
        AddVariableDialog(
            name = newVarName,
            value = newVarValue,
            onNameChange = onNewVarNameChange,
            onValueChange = onNewVarValueChange,
            onSave = onSaveVariable,
            onDismiss = onDismissAddVar
        )
    }
    if (showVariablesDialog) {
        VariablesListDialog(
            variables = variables,
            isStoreMode = isStoreMode,
            onSelectVariable = onSelectVariable,
            onToggleStoreMode = onToggleStoreMode,
            onDismiss = onDismissVariables
        )
    }
}
