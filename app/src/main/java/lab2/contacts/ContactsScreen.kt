package lab2.contacts

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat

@Composable
fun ContactsScreen() {

    val context = LocalContext.current

    var hasPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.READ_CONTACTS
            ) == PackageManager.PERMISSION_GRANTED
        )
    }

    var selectedContact by remember {
        mutableStateOf<Contact?>(null)
    }

    val launcher =
        rememberLauncherForActivityResult(
            ActivityResultContracts.RequestPermission()
        ) { granted ->
            hasPermission = granted
        }

    val contacts = remember(hasPermission) {
        if (hasPermission)
            context.fetchAllContacts()
        else
            emptyList()
    }

    Scaffold { paddingValues ->

        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {

            if (!hasPermission) {

                Column(
                    modifier = Modifier.padding(16.dp)
                ) {

                    Text(
                        text = "Нет разрешения на чтение контактов"
                    )

                    Spacer(
                        modifier = Modifier.height(8.dp)
                    )

                    Button(
                        onClick = {
                            launcher.launch(
                                Manifest.permission.READ_CONTACTS
                            )
                        }
                    ) {
                        Text("Запросить разрешение")
                    }
                }
            }
            else {

                LazyColumn {

                    items(contacts) { contact ->

                        ListItem(
                            headlineContent = {
                                Text(
                                    contact.name ?: "Без имени"
                                )
                            },
                            modifier = Modifier.clickable {
                                selectedContact = contact
                            }
                        )

                        HorizontalDivider()
                    }
                }
            }
        }
    }

    selectedContact?.let { contact ->

        AlertDialog(
            onDismissRequest = {
                selectedContact = null
            },
            title = {
                Text(contact.name ?: "Контакт")
            },
            text = {

                Column {

                    Text(
                        "Телефон: ${
                            contact.phoneNumber ?: "-"
                        }"
                    )

                    Spacer(
                        modifier = Modifier.height(8.dp)
                    )

                    Text(
                        "Email: ${
                            contact.email ?: "-"
                        }"
                    )
                }
            },
            confirmButton = {

                TextButton(
                    onClick = {
                        selectedContact = null
                    }
                ) {
                    Text("OK")
                }
            }
        )
    }
}