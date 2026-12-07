package com.example.system_mini_capstone.dictionary

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.system_mini_capstone.SignLinkBaseActivity
import com.example.system_mini_capstone.admin.lcms.LessonItem
import com.example.system_mini_capstone.admin.lcms.LessonRepository
import com.example.system_mini_capstone.admin.lcms.LessonRepositoryImpl
import com.example.system_mini_capstone.ui.components.SignLinkBackButton
import com.example.system_mini_capstone.ui.components.SignLinkCard
import com.example.system_mini_capstone.ui.theme.SignLinkColors
import com.example.system_mini_capstone.ui.theme.System_mini_capstoneTheme
import kotlinx.coroutines.launch

class LessonViewerActivity : SignLinkBaseActivity() {

    private val repository: LessonRepository = LessonRepositoryImpl()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val lessonId = intent.getStringExtra(EXTRA_LESSON_ID) ?: ""

        setContent {
            System_mini_capstoneTheme {
                var lesson by remember { mutableStateOf<LessonItem?>(null) }
                var isLoading by remember { mutableStateOf(true) }
                val scope = rememberCoroutineScope()

                LaunchedEffect(lessonId) {
                    isLoading = true
                    lesson = repository.getLessonById(lessonId)
                    isLoading = false
                }

                LessonViewerScreen(
                    lesson = lesson,
                    isLoading = isLoading,
                    onBack = { finish() }
                )
            }
        }
    }

    companion object {
        const val EXTRA_LESSON_ID = "extra_lesson_id"
    }
}

@Composable
fun LessonViewerScreen(
    lesson: LessonItem?,
    isLoading: Boolean,
    onBack: () -> Unit
) {
    Scaffold { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .background(SignLinkColors.background)
                .padding(innerPadding),
            contentPadding = PaddingValues(
                start = 24.dp,
                end = 24.dp,
                top = WindowInsets.statusBars.asPaddingValues().calculateTopPadding() + 16.dp,
                bottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding() + 24.dp
            ),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            // Header Row: Back button
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    SignLinkBackButton(onClick = onBack)
                }
            }

            if (isLoading) {
                item {
                    Box(
                        modifier = Modifier.fillMaxWidth().padding(48.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator()
                    }
                }
            } else if (lesson == null) {
                item {
                    SignLinkCard {
                        Text("Lesson not found.", color = SignLinkColors.error)
                    }
                }
            } else {
                // Title, Category, Difficulty, Estimated Minutes
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = lesson.category.uppercase(),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp,
                                color = SignLinkColors.accentPurple,
                                letterSpacing = 1.sp
                            )
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = SignLinkColors.blueTint
                            ) {
                                Text(
                                    text = "${lesson.difficulty.label} • ${lesson.estimatedMinutes} min",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = SignLinkColors.primary,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }

                        Text(
                            text = lesson.title,
                            style = MaterialTheme.typography.displayLarge,
                            fontWeight = FontWeight.Bold,
                            fontSize = 32.sp,
                            color = SignLinkColors.onBackground
                        )

                        Text(
                            text = lesson.description,
                            style = MaterialTheme.typography.bodyLarge,
                            fontSize = 16.sp,
                            color = SignLinkColors.secondaryText
                        )
                    }
                }

                // Instruction Steps Header
                item {
                    Text(
                        text = "Instruction Steps",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        fontSize = 20.sp,
                        color = SignLinkColors.onBackground
                    )
                }

                // Numbered Step Cards
                itemsIndexed(lesson.instructionSteps) { index, step ->
                    SignLinkCard {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(16.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Surface(
                                modifier = Modifier.size(36.dp),
                                shape = RoundedCornerShape(10.dp),
                                color = SignLinkColors.purpleTint
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = "${index + 1}",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = SignLinkColors.accentPurple
                                    )
                                }
                            }

                            Text(
                                text = step,
                                style = MaterialTheme.typography.bodyMedium,
                                fontSize = 16.sp,
                                color = SignLinkColors.onBackground,
                                modifier = Modifier.weight(1f).padding(top = 6.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}
