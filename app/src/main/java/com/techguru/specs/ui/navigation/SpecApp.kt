package com.techguru.specs.ui.navigation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.techguru.specs.data.DeviceInfoRepository
import com.techguru.specs.data.SpecCategory
import com.techguru.specs.ui.components.SpecList
import com.techguru.specs.ui.screens.LiveScreen

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SpecApp() {
    val navController = rememberNavController()
    val context = LocalContext.current
    val repo = remember { DeviceInfoRepository(context.applicationContext) }

    NavHost(navController = navController, startDestination = "home") {
        composable("home") {
            Scaffold(
                topBar = { TopAppBar(title = { Text("SpecGuru") }) },
            ) { padding ->
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding)
                        .verticalScroll(rememberScrollState())
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    SpecCategory.entries.forEach { category ->
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            onClick = { navController.navigate(category.route) },
                        ) {
                            Text(
                                text = category.title,
                                style = MaterialTheme.typography.titleMedium,
                                modifier = Modifier.padding(20.dp),
                            )
                        }
                    }
                }
            }
        }

        SpecCategory.entries.forEach { category ->
            composable(category.route) {
                val title = if (category == SpecCategory.LIVE) category.title
                else remember(category) { repo.section(category).title }
                Scaffold(
                    topBar = {
                        TopAppBar(
                            title = { Text(title) },
                            navigationIcon = {
                                IconButton(onClick = { navController.popBackStack() }) {
                                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Geri")
                                }
                            },
                        )
                    },
                ) { padding ->
                    if (category == SpecCategory.LIVE) {
                        LiveScreen(modifier = Modifier.padding(padding))
                    } else {
                        val section = remember(category) { repo.section(category) }
                        SpecList(items = section.items, modifier = Modifier.padding(padding))
                    }
                }
            }
        }
    }
}
