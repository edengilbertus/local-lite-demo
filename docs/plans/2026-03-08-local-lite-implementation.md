# Local Lite Implementation Plan

> **For Claude:** REQUIRED SUB-SKILL: Use superpowers:executing-plans to implement this plan task-by-task.

**Goal:** Build an Android on-device LLM chat app using ExecuTorch, Jetpack Compose, and MVVM architecture with conversation persistence.

**Architecture:** MVVM with Hilt DI. Room database for conversation/message persistence. ExecuTorch `LlmModule` wrapped in an `InferenceEngine` abstraction. Compose Navigation with 3 screens (ConversationList, Chat, Settings). WorkManager for background model downloads.

**Tech Stack:** Kotlin 2.0.21, Jetpack Compose (BOM 2024.09.00), Material 3, Hilt 2.59.2, Room 2.7.2, Navigation Compose 2.9.7, WorkManager 2.11.1, ExecuTorch 1.1.0, Coil 3.4.0, OkHttp 5.3.2, KSP 2.0.21-1.0.28

---

## Task 1: Project Dependencies & Build Configuration

**Files:**
- Modify: `gradle/libs.versions.toml`
- Modify: `build.gradle.kts` (root)
- Modify: `settings.gradle.kts`
- Modify: `app/build.gradle.kts`
- Modify: `app/src/main/AndroidManifest.xml`

**Step 1: Update the version catalog**

Replace the entire `gradle/libs.versions.toml` with:

```toml
[versions]
agp = "9.0.1"
kotlin = "2.0.21"
ksp = "2.0.21-1.0.28"
hilt = "2.59.2"
room = "2.7.2"
composeBom = "2024.09.00"
navigationCompose = "2.9.7"
lifecycleRuntimeKtx = "2.6.1"
activityCompose = "1.8.0"
coreKtx = "1.10.1"
workManager = "2.11.1"
coil = "3.4.0"
okhttp = "5.3.2"
kotlinxSerialization = "1.7.3"
executorch = "1.1.0"
junit = "4.13.2"
junitVersion = "1.1.5"
espressoCore = "3.5.1"
coroutinesTest = "1.8.1"
hiltNavigationCompose = "1.2.0"

[libraries]
androidx-core-ktx = { group = "androidx.core", name = "core-ktx", version.ref = "coreKtx" }
androidx-lifecycle-runtime-ktx = { group = "androidx.lifecycle", name = "lifecycle-runtime-ktx", version.ref = "lifecycleRuntimeKtx" }
androidx-lifecycle-runtime-compose = { group = "androidx.lifecycle", name = "lifecycle-runtime-compose", version.ref = "lifecycleRuntimeKtx" }
androidx-lifecycle-viewmodel-compose = { group = "androidx.lifecycle", name = "lifecycle-viewmodel-compose", version.ref = "lifecycleRuntimeKtx" }
androidx-activity-compose = { group = "androidx.activity", name = "activity-compose", version.ref = "activityCompose" }
androidx-compose-bom = { group = "androidx.compose", name = "compose-bom", version.ref = "composeBom" }
androidx-compose-ui = { group = "androidx.compose.ui", name = "ui" }
androidx-compose-ui-graphics = { group = "androidx.compose.ui", name = "ui-graphics" }
androidx-compose-ui-tooling = { group = "androidx.compose.ui", name = "ui-tooling" }
androidx-compose-ui-tooling-preview = { group = "androidx.compose.ui", name = "ui-tooling-preview" }
androidx-compose-ui-test-manifest = { group = "androidx.compose.ui", name = "ui-test-manifest" }
androidx-compose-ui-test-junit4 = { group = "androidx.compose.ui", name = "ui-test-junit4" }
androidx-compose-material3 = { group = "androidx.compose.material3", name = "material3" }
androidx-compose-material-icons-extended = { group = "androidx.compose.material", name = "material-icons-extended" }

# Hilt
hilt-android = { group = "com.google.dagger", name = "hilt-android", version.ref = "hilt" }
hilt-compiler = { group = "com.google.dagger", name = "hilt-android-compiler", version.ref = "hilt" }
hilt-navigation-compose = { group = "androidx.hilt", name = "hilt-navigation-compose", version.ref = "hiltNavigationCompose" }

# Room
room-runtime = { group = "androidx.room", name = "room-runtime", version.ref = "room" }
room-ktx = { group = "androidx.room", name = "room-ktx", version.ref = "room" }
room-compiler = { group = "androidx.room", name = "room-compiler", version.ref = "room" }

# Navigation
navigation-compose = { group = "androidx.navigation", name = "navigation-compose", version.ref = "navigationCompose" }

# WorkManager
work-runtime-ktx = { group = "androidx.work", name = "work-runtime-ktx", version.ref = "workManager" }
hilt-work = { group = "androidx.hilt", name = "hilt-work", version.ref = "hiltNavigationCompose" }
hilt-work-compiler = { group = "androidx.hilt", name = "hilt-compiler", version.ref = "hiltNavigationCompose" }

# Network & Image
coil-compose = { group = "io.coil-kt.coil3", name = "coil-compose", version.ref = "coil" }
coil-network-okhttp = { group = "io.coil-kt.coil3", name = "coil-network-okhttp", version.ref = "coil" }
okhttp = { group = "com.squareup.okhttp3", name = "okhttp", version.ref = "okhttp" }

# Serialization
kotlinx-serialization-json = { group = "org.jetbrains.kotlinx", name = "kotlinx-serialization-json", version.ref = "kotlinxSerialization" }

# ExecuTorch
executorch-android = { group = "org.pytorch", name = "executorch-android", version.ref = "executorch" }

# Testing
junit = { group = "junit", name = "junit", version.ref = "junit" }
androidx-junit = { group = "androidx.test.ext", name = "junit", version.ref = "junitVersion" }
androidx-espresso-core = { group = "androidx.test.espresso", name = "espresso-core", version.ref = "espressoCore" }
kotlinx-coroutines-test = { group = "org.jetbrains.kotlinx", name = "kotlinx-coroutines-test", version.ref = "coroutinesTest" }

[plugins]
android-application = { id = "com.android.application", version.ref = "agp" }
kotlin-compose = { id = "org.jetbrains.kotlin.plugin.compose", version.ref = "kotlin" }
ksp = { id = "com.google.devtools.ksp", version.ref = "ksp" }
hilt = { id = "com.google.dagger.hilt.android", version.ref = "hilt" }
kotlin-serialization = { id = "org.jetbrains.kotlin.plugin.serialization", version.ref = "kotlin" }
```

**Step 2: Update root `build.gradle.kts`**

```kotlin
// Top-level build file where you can add configuration options common to all sub-projects/modules.
plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.kotlin.compose) apply false
    alias(libs.plugins.ksp) apply false
    alias(libs.plugins.hilt) apply false
    alias(libs.plugins.kotlin.serialization) apply false
}
```

**Step 3: Update `app/build.gradle.kts`**

```kotlin
plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.ksp)
    alias(libs.plugins.hilt)
    alias(libs.plugins.kotlin.serialization)
}

android {
    namespace = "com.carthigan.locallite"
    compileSdk {
        version = release(36) {
            minorApiLevel = 1
        }
    }

    defaultConfig {
        applicationId = "com.carthigan.locallite"
        minSdk = 29
        targetSdk = 36
        versionCode = 1
        versionName = "1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
    buildFeatures {
        compose = true
    }
}

dependencies {
    // Core
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.activity.compose)

    // Compose
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.material.icons.extended)

    // Hilt
    implementation(libs.hilt.android)
    ksp(libs.hilt.compiler)
    implementation(libs.hilt.navigation.compose)

    // Room
    implementation(libs.room.runtime)
    implementation(libs.room.ktx)
    ksp(libs.room.compiler)

    // Navigation
    implementation(libs.navigation.compose)

    // WorkManager
    implementation(libs.work.runtime.ktx)
    implementation(libs.hilt.work)
    ksp(libs.hilt.work.compiler)

    // Network & Image
    implementation(libs.coil.compose)
    implementation(libs.coil.network.okhttp)
    implementation(libs.okhttp)

    // Serialization
    implementation(libs.kotlinx.serialization.json)

    // ExecuTorch
    implementation(libs.executorch.android)

    // Testing
    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.coroutines.test)
    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    debugImplementation(libs.androidx.compose.ui.tooling)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
}
```

**Step 4: Update `AndroidManifest.xml`**

```xml
<?xml version="1.0" encoding="utf-8"?>
<manifest xmlns:android="http://schemas.android.com/apk/res/android"
    xmlns:tools="http://schemas.android.com/tools">

    <uses-permission android:name="android.permission.INTERNET" />

    <application
        android:name=".LocalLiteApp"
        android:allowBackup="true"
        android:dataExtractionRules="@xml/data_extraction_rules"
        android:fullBackupContent="@xml/backup_rules"
        android:icon="@mipmap/ic_launcher"
        android:label="@string/app_name"
        android:largeHeap="true"
        android:roundIcon="@mipmap/ic_launcher_round"
        android:supportsRtl="true"
        android:theme="@style/Theme.LocalLite">
        <activity
            android:name=".MainActivity"
            android:exported="true"
            android:label="@string/app_name"
            android:theme="@style/Theme.LocalLite">
            <intent-filter>
                <action android:name="android.intent.action.MAIN" />
                <category android:name="android.intent.category.LAUNCHER" />
            </intent-filter>
        </activity>
    </application>

</manifest>
```

**Step 5: Sync and verify build compiles**

Run: `./gradlew assembleDebug` from the `LocalLite/` directory.
Expected: BUILD SUCCESSFUL (may show warnings, but no errors).

**Step 6: Commit**

```bash
git add -A
git commit -m "chore: add all project dependencies (Hilt, Room, Navigation, ExecuTorch, etc.)"
```

---

## Task 2: Hilt Application Class & DI Module Shell

**Files:**
- Create: `app/src/main/java/com/carthigan/locallite/LocalLiteApp.kt`
- Create: `app/src/main/java/com/carthigan/locallite/di/AppModule.kt`

**Step 1: Create the Hilt Application class**

```kotlin
// LocalLiteApp.kt
package com.carthigan.locallite

import android.app.Application
import dagger.hilt.android.HiltAndroidApp

@HiltAndroidApp
class LocalLiteApp : Application()
```

**Step 2: Create the DI module shell**

```kotlin
// di/AppModule.kt
package com.carthigan.locallite.di

import android.content.Context
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object AppModule {

    @Provides
    @Singleton
    fun provideModelsDirectory(@ApplicationContext context: Context): java.io.File {
        return java.io.File(context.filesDir, "models")
    }
}
```

**Step 3: Annotate MainActivity with `@AndroidEntryPoint`**

Update `MainActivity.kt`:

```kotlin
package com.carthigan.locallite

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import com.carthigan.locallite.ui.theme.LocalLiteTheme
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            LocalLiteTheme {
                Surface(modifier = Modifier.fillMaxSize()) {
                    // Navigation will go here in Task 10
                }
            }
        }
    }
}
```

**Step 4: Verify build**

Run: `./gradlew assembleDebug`
Expected: BUILD SUCCESSFUL

**Step 5: Commit**

```bash
git add -A
git commit -m "feat: add Hilt application class and DI module shell"
```

---

## Task 3: Data Models — Entities & Enums

**Files:**
- Create: `app/src/main/java/com/carthigan/locallite/data/model/Conversation.kt`
- Create: `app/src/main/java/com/carthigan/locallite/data/model/ChatMessage.kt`
- Create: `app/src/main/java/com/carthigan/locallite/data/model/AppModel.kt`
- Create: `app/src/main/java/com/carthigan/locallite/data/model/Role.kt`
- Create: `app/src/test/java/com/carthigan/locallite/data/model/ChatMessageTest.kt`

**Step 1: Create the Role enum**

```kotlin
// data/model/Role.kt
package com.carthigan.locallite.data.model

enum class Role {
    USER, ASSISTANT, SYSTEM
}
```

**Step 2: Create the Conversation entity**

```kotlin
// data/model/Conversation.kt
package com.carthigan.locallite.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey
import java.util.UUID

@Entity(tableName = "conversations")
data class Conversation(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val title: String,
    val modelId: String,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)
```

**Step 3: Create the ChatMessage entity**

```kotlin
// data/model/ChatMessage.kt
package com.carthigan.locallite.data.model

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import java.util.UUID

@Entity(
    tableName = "messages",
    foreignKeys = [
        ForeignKey(
            entity = Conversation::class,
            parentColumns = ["id"],
            childColumns = ["conversationId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("conversationId")]
)
data class ChatMessage(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val conversationId: String,
    val role: Role,
    val content: String,
    val imageUri: String? = null,
    val timestamp: Long = System.currentTimeMillis(),
    val tokensPerSecond: Float? = null
) {
    /**
     * Whether the model is currently in a thinking block (opened but not closed).
     */
    val isThinking: Boolean
        get() = content.contains("<think>") && !content.contains("</think>")

    /**
     * Parsed content split into thinking and visible portions.
     * Mirrors the iOS QwenChat parsing logic.
     */
    fun parsedContent(): Pair<String?, String> {
        val startTag = "<think>"
        val endTag = "</think>"

        val startIndex = content.indexOf(startTag)
        if (startIndex == -1) return null to content

        val endIndex = content.indexOf(endTag)
        return if (endIndex != -1) {
            // Complete thinking block
            val thinking = content.substring(startIndex + startTag.length, endIndex).trim()
            val visible = (content.substring(0, startIndex) +
                    content.substring(endIndex + endTag.length)).trim()
            (thinking.ifEmpty { null }) to visible
        } else {
            // Still streaming — no closing tag yet
            val thinking = content.substring(startIndex + startTag.length).trim()
            thinking to ""
        }
    }
}
```

**Step 4: Create the AppModel enum**

```kotlin
// data/model/AppModel.kt
package com.carthigan.locallite.data.model

enum class AppModel(
    val displayName: String,
    val fileName: String,
    val tokenizerFile: String,
    val paramCount: String,
    val sizeOnDisk: String,
    val supportsVision: Boolean,
    val downloadUrl: String
) {
    QWEN3_0_6B(
        displayName = "Qwen 3 0.6B",
        fileName = "qwen3_0_6b.pte",
        tokenizerFile = "qwen3_tokenizer.bin",
        paramCount = "0.6B",
        sizeOnDisk = "~400 MB",
        supportsVision = false,
        downloadUrl = "" // TODO: fill with HuggingFace URL once .pte files are hosted
    ),
    QWEN3_1_7B(
        displayName = "Qwen 3 1.7B",
        fileName = "qwen3_1_7b.pte",
        tokenizerFile = "qwen3_tokenizer.bin",
        paramCount = "1.7B",
        sizeOnDisk = "~1.0 GB",
        supportsVision = false,
        downloadUrl = "" // TODO: fill with HuggingFace URL once .pte files are hosted
    ),
    QWEN3_4B(
        displayName = "Qwen 3 4B",
        fileName = "qwen3_4b.pte",
        tokenizerFile = "qwen3_tokenizer.bin",
        paramCount = "4B",
        sizeOnDisk = "~2.3 GB",
        supportsVision = false,
        downloadUrl = "" // TODO: fill with HuggingFace URL once .pte files are hosted
    );

    companion object {
        fun fromFileName(name: String): AppModel? = entries.find { it.fileName == name }
    }
}
```

**Step 5: Write tests for ChatMessage parsing**

```kotlin
// app/src/test/java/com/carthigan/locallite/data/model/ChatMessageTest.kt
package com.carthigan.locallite.data.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ChatMessageTest {

    private fun msg(content: String) = ChatMessage(
        conversationId = "test",
        role = Role.ASSISTANT,
        content = content
    )

    @Test
    fun `parsedContent with no think tags returns null thinking and full content`() {
        val m = msg("Hello world")
        val (thinking, visible) = m.parsedContent()
        assertNull(thinking)
        assertEquals("Hello world", visible)
        assertFalse(m.isThinking)
    }

    @Test
    fun `parsedContent with complete think block extracts thinking and visible`() {
        val m = msg("<think>reasoning here</think>The answer is 42.")
        val (thinking, visible) = m.parsedContent()
        assertEquals("reasoning here", thinking)
        assertEquals("The answer is 42.", visible)
        assertFalse(m.isThinking)
    }

    @Test
    fun `parsedContent with open think block returns thinking and empty visible`() {
        val m = msg("<think>still reasoning...")
        val (thinking, visible) = m.parsedContent()
        assertEquals("still reasoning...", thinking)
        assertEquals("", visible)
        assertTrue(m.isThinking)
    }

    @Test
    fun `parsedContent with empty think block returns null thinking`() {
        val m = msg("<think></think>Just the answer.")
        val (thinking, visible) = m.parsedContent()
        assertNull(thinking)
        assertEquals("Just the answer.", visible)
    }

    @Test
    fun `parsedContent with text before and after think block`() {
        val m = msg("Before <think>middle</think> After")
        val (thinking, visible) = m.parsedContent()
        assertEquals("middle", thinking)
        assertEquals("Before  After", visible)
    }
}
```

**Step 6: Run tests**

Run: `./gradlew :app:testDebugUnitTest --tests "com.carthigan.locallite.data.model.ChatMessageTest"`
Expected: All 5 tests PASS

**Step 7: Commit**

```bash
git add -A
git commit -m "feat: add data models (Conversation, ChatMessage, AppModel, Role) with parsing tests"
```

---

## Task 4: Room Database, DAOs, and Type Converters

**Files:**
- Create: `app/src/main/java/com/carthigan/locallite/data/local/Converters.kt`
- Create: `app/src/main/java/com/carthigan/locallite/data/local/ConversationDao.kt`
- Create: `app/src/main/java/com/carthigan/locallite/data/local/MessageDao.kt`
- Create: `app/src/main/java/com/carthigan/locallite/data/local/AppDatabase.kt`
- Modify: `app/src/main/java/com/carthigan/locallite/di/AppModule.kt`

**Step 1: Create type converters**

```kotlin
// data/local/Converters.kt
package com.carthigan.locallite.data.local

import androidx.room.TypeConverter
import com.carthigan.locallite.data.model.Role

class Converters {
    @TypeConverter
    fun fromRole(role: Role): String = role.name

    @TypeConverter
    fun toRole(value: String): Role = Role.valueOf(value)
}
```

**Step 2: Create ConversationDao**

```kotlin
// data/local/ConversationDao.kt
package com.carthigan.locallite.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.carthigan.locallite.data.model.Conversation
import kotlinx.coroutines.flow.Flow

@Dao
interface ConversationDao {
    @Query("SELECT * FROM conversations ORDER BY updatedAt DESC")
    fun getAllConversations(): Flow<List<Conversation>>

    @Query("SELECT * FROM conversations WHERE id = :id")
    suspend fun getConversationById(id: String): Conversation?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertConversation(conversation: Conversation)

    @Update
    suspend fun updateConversation(conversation: Conversation)

    @Delete
    suspend fun deleteConversation(conversation: Conversation)

    @Query("DELETE FROM conversations WHERE id = :id")
    suspend fun deleteConversationById(id: String)
}
```

**Step 3: Create MessageDao**

```kotlin
// data/local/MessageDao.kt
package com.carthigan.locallite.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.carthigan.locallite.data.model.ChatMessage
import kotlinx.coroutines.flow.Flow

@Dao
interface MessageDao {
    @Query("SELECT * FROM messages WHERE conversationId = :conversationId ORDER BY timestamp ASC")
    fun getMessagesForConversation(conversationId: String): Flow<List<ChatMessage>>

    @Query("SELECT * FROM messages WHERE conversationId = :conversationId ORDER BY timestamp ASC")
    suspend fun getMessagesForConversationOnce(conversationId: String): List<ChatMessage>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMessage(message: ChatMessage)

    @Update
    suspend fun updateMessage(message: ChatMessage)

    @Query("DELETE FROM messages WHERE conversationId = :conversationId")
    suspend fun deleteMessagesForConversation(conversationId: String)
}
```

**Step 4: Create AppDatabase**

```kotlin
// data/local/AppDatabase.kt
package com.carthigan.locallite.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import com.carthigan.locallite.data.model.ChatMessage
import com.carthigan.locallite.data.model.Conversation

@Database(
    entities = [Conversation::class, ChatMessage::class],
    version = 1,
    exportSchema = false
)
@TypeConverters(Converters::class)
abstract class AppDatabase : RoomDatabase() {
    abstract fun conversationDao(): ConversationDao
    abstract fun messageDao(): MessageDao
}
```

**Step 5: Add database provider to AppModule**

Add these providers to `di/AppModule.kt`:

```kotlin
// di/AppModule.kt
package com.carthigan.locallite.di

import android.content.Context
import androidx.room.Room
import com.carthigan.locallite.data.local.AppDatabase
import com.carthigan.locallite.data.local.ConversationDao
import com.carthigan.locallite.data.local.MessageDao
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import java.io.File
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object AppModule {

    @Provides
    @Singleton
    fun provideModelsDirectory(@ApplicationContext context: Context): File {
        return File(context.filesDir, "models").also { it.mkdirs() }
    }

    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): AppDatabase {
        return Room.databaseBuilder(
            context,
            AppDatabase::class.java,
            "local_lite_db"
        ).build()
    }

    @Provides
    fun provideConversationDao(db: AppDatabase): ConversationDao = db.conversationDao()

    @Provides
    fun provideMessageDao(db: AppDatabase): MessageDao = db.messageDao()
}
```

**Step 6: Verify build**

Run: `./gradlew assembleDebug`
Expected: BUILD SUCCESSFUL

**Step 7: Commit**

```bash
git add -A
git commit -m "feat: add Room database, DAOs, and type converters"
```

---

## Task 5: ChatRepository

**Files:**
- Create: `app/src/main/java/com/carthigan/locallite/data/repository/ChatRepository.kt`

**Step 1: Create the repository**

```kotlin
// data/repository/ChatRepository.kt
package com.carthigan.locallite.data.repository

import com.carthigan.locallite.data.local.ConversationDao
import com.carthigan.locallite.data.local.MessageDao
import com.carthigan.locallite.data.model.ChatMessage
import com.carthigan.locallite.data.model.Conversation
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ChatRepository @Inject constructor(
    private val conversationDao: ConversationDao,
    private val messageDao: MessageDao
) {
    fun getAllConversations(): Flow<List<Conversation>> =
        conversationDao.getAllConversations()

    suspend fun getConversation(id: String): Conversation? =
        conversationDao.getConversationById(id)

    suspend fun createConversation(conversation: Conversation) =
        conversationDao.insertConversation(conversation)

    suspend fun updateConversation(conversation: Conversation) =
        conversationDao.updateConversation(conversation)

    suspend fun deleteConversation(id: String) =
        conversationDao.deleteConversationById(id)

    fun getMessages(conversationId: String): Flow<List<ChatMessage>> =
        messageDao.getMessagesForConversation(conversationId)

    suspend fun getMessagesOnce(conversationId: String): List<ChatMessage> =
        messageDao.getMessagesForConversationOnce(conversationId)

    suspend fun insertMessage(message: ChatMessage) =
        messageDao.insertMessage(message)

    suspend fun updateMessage(message: ChatMessage) =
        messageDao.updateMessage(message)
}
```

**Step 2: Verify build**

Run: `./gradlew assembleDebug`
Expected: BUILD SUCCESSFUL

**Step 3: Commit**

```bash
git add -A
git commit -m "feat: add ChatRepository for conversation and message persistence"
```

---

## Task 6: InferenceEngine (ExecuTorch Wrapper)

**Files:**
- Create: `app/src/main/java/com/carthigan/locallite/inference/InferenceEngine.kt`

**Step 1: Create the inference engine**

This wraps ExecuTorch's `LlmModule` and exposes a coroutine-friendly streaming API.

```kotlin
// inference/InferenceEngine.kt
package com.carthigan.locallite.inference

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.withContext
import org.pytorch.executorch.extension.llm.LlmCallback
import org.pytorch.executorch.extension.llm.LlmModule
import javax.inject.Inject
import javax.inject.Singleton

data class GenerationStats(
    val tokensPerSecond: Float
)

sealed class GenerationToken {
    data class Token(val text: String) : GenerationToken()
    data class Stats(val stats: GenerationStats) : GenerationToken()
    data object Done : GenerationToken()
}

@Singleton
class InferenceEngine @Inject constructor() {

    private var llmModule: LlmModule? = null

    @Volatile
    private var isLoaded = false

    @Volatile
    private var shouldStop = false

    val loaded: Boolean get() = isLoaded

    suspend fun loadModel(
        modelPath: String,
        tokenizerPath: String,
        temperature: Float = 0.7f
    ) = withContext(Dispatchers.IO) {
        release()
        llmModule = LlmModule(modelPath, tokenizerPath, temperature)
        llmModule?.load()
        isLoaded = true
    }

    fun generate(
        prompt: String,
        maxTokens: Int = 1024
    ): Flow<GenerationToken> = callbackFlow {
        shouldStop = false
        val module = llmModule ?: run {
            close(IllegalStateException("Model not loaded"))
            return@callbackFlow
        }

        val callback = object : LlmCallback {
            override fun onResult(result: String) {
                if (!shouldStop) {
                    trySend(GenerationToken.Token(result))
                }
            }

            override fun onStats(stats: String) {
                // ExecuTorch stats format: "tok/s" as a string
                val tps = stats.replace(Regex("[^0-9.]"), "").toFloatOrNull() ?: 0f
                trySend(GenerationToken.Stats(GenerationStats(tps)))
            }
        }

        try {
            withContext(Dispatchers.IO) {
                module.generate(prompt, maxTokens, callback)
            }
            trySend(GenerationToken.Done)
        } catch (e: Exception) {
            close(e)
        }

        awaitClose {
            stop()
        }
    }

    fun stop() {
        shouldStop = true
        try {
            llmModule?.stop()
        } catch (_: Exception) {
            // Best-effort stop
        }
    }

    fun resetContext() {
        try {
            llmModule?.resetContext()
        } catch (_: Exception) {
            // Ignore if not loaded
        }
    }

    fun release() {
        shouldStop = true
        isLoaded = false
        llmModule = null
    }
}
```

**Step 2: Verify build**

Run: `./gradlew assembleDebug`
Expected: BUILD SUCCESSFUL

**Step 3: Commit**

```bash
git add -A
git commit -m "feat: add InferenceEngine wrapping ExecuTorch LlmModule with Flow-based streaming"
```

---

## Task 7: ModelManager

**Files:**
- Create: `app/src/main/java/com/carthigan/locallite/inference/ModelManager.kt`

**Step 1: Create the model manager**

```kotlin
// inference/ModelManager.kt
package com.carthigan.locallite.inference

import com.carthigan.locallite.data.model.AppModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton

sealed class ModelState {
    data object Idle : ModelState()
    data class Loading(val model: AppModel, val progress: String) : ModelState()
    data class Ready(val model: AppModel) : ModelState()
    data class Error(val message: String) : ModelState()
}

@Singleton
class ModelManager @Inject constructor(
    private val modelsDir: File,
    private val inferenceEngine: InferenceEngine
) {
    private val _modelState = MutableStateFlow<ModelState>(ModelState.Idle)
    val modelState: StateFlow<ModelState> = _modelState.asStateFlow()

    private val _currentModel = MutableStateFlow<AppModel?>(null)
    val currentModel: StateFlow<AppModel?> = _currentModel.asStateFlow()

    /**
     * Check if a model's .pte file exists on disk.
     */
    fun isModelDownloaded(model: AppModel): Boolean {
        return File(modelsDir, model.fileName).exists()
    }

    /**
     * Get the list of all downloaded models.
     */
    fun getDownloadedModels(): List<AppModel> {
        return AppModel.entries.filter { isModelDownloaded(it) }
    }

    /**
     * Load a model into the inference engine.
     */
    suspend fun loadModel(model: AppModel, temperature: Float = 0.7f) {
        val modelFile = File(modelsDir, model.fileName)
        val tokenizerFile = File(modelsDir, model.tokenizerFile)

        if (!modelFile.exists()) {
            _modelState.value = ModelState.Error("Model file not found. Download it first.")
            return
        }

        if (!tokenizerFile.exists()) {
            _modelState.value = ModelState.Error("Tokenizer file not found. Download it first.")
            return
        }

        _modelState.value = ModelState.Loading(model, "Loading ${model.displayName}...")

        try {
            inferenceEngine.loadModel(
                modelPath = modelFile.absolutePath,
                tokenizerPath = tokenizerFile.absolutePath,
                temperature = temperature
            )
            _currentModel.value = model
            _modelState.value = ModelState.Ready(model)
        } catch (e: Exception) {
            _modelState.value = ModelState.Error(
                "Failed to load ${model.displayName}: ${e.message}"
            )
        }
    }

    /**
     * Switch to a different model. Releases the current model first.
     */
    suspend fun switchModel(newModel: AppModel, temperature: Float = 0.7f) {
        if (_currentModel.value == newModel && inferenceEngine.loaded) return
        releaseModel()
        loadModel(newModel, temperature)
    }

    /**
     * Release the current model and free memory.
     */
    fun releaseModel() {
        inferenceEngine.release()
        _currentModel.value = null
        _modelState.value = ModelState.Idle
    }

    /**
     * Delete a downloaded model from disk.
     */
    suspend fun deleteModel(model: AppModel) = withContext(Dispatchers.IO) {
        if (_currentModel.value == model) {
            releaseModel()
        }
        File(modelsDir, model.fileName).delete()
        // Don't delete tokenizer — it may be shared across model sizes
    }
}
```

**Step 2: Verify build**

Run: `./gradlew assembleDebug`
Expected: BUILD SUCCESSFUL

**Step 3: Commit**

```bash
git add -A
git commit -m "feat: add ModelManager for model lifecycle, switching, and download state"
```

---

## Task 8: Model Download Worker

**Files:**
- Create: `app/src/main/java/com/carthigan/locallite/worker/ModelDownloadWorker.kt`

**Step 1: Create the download worker**

```kotlin
// worker/ModelDownloadWorker.kt
package com.carthigan.locallite.worker

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.Data
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream
import java.util.concurrent.TimeUnit

@HiltWorker
class ModelDownloadWorker @AssistedInject constructor(
    @Assisted appContext: Context,
    @Assisted params: WorkerParameters,
    private val okHttpClient: OkHttpClient
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val url = inputData.getString(KEY_DOWNLOAD_URL) ?: return Result.failure()
        val fileName = inputData.getString(KEY_FILE_NAME) ?: return Result.failure()
        val modelsDir = File(applicationContext.filesDir, "models").also { it.mkdirs() }
        val outputFile = File(modelsDir, fileName)
        val tempFile = File(modelsDir, "$fileName.tmp")

        return try {
            val request = Request.Builder().url(url).build()
            val response = okHttpClient.newCall(request).execute()

            if (!response.isSuccessful) {
                return Result.failure(workDataOf(KEY_ERROR to "HTTP ${response.code}"))
            }

            val body = response.body ?: return Result.failure(
                workDataOf(KEY_ERROR to "Empty response body")
            )

            val totalBytes = body.contentLength()
            var downloadedBytes = 0L

            body.byteStream().use { input ->
                FileOutputStream(tempFile).use { output ->
                    val buffer = ByteArray(8192)
                    var bytesRead: Int
                    while (input.read(buffer).also { bytesRead = it } != -1) {
                        if (isStopped) {
                            tempFile.delete()
                            return Result.failure(workDataOf(KEY_ERROR to "Cancelled"))
                        }
                        output.write(buffer, 0, bytesRead)
                        downloadedBytes += bytesRead

                        if (totalBytes > 0) {
                            val progress = (downloadedBytes * 100 / totalBytes).toInt()
                            setProgress(workDataOf(KEY_PROGRESS to progress))
                        }
                    }
                }
            }

            // Rename temp file to final file
            tempFile.renameTo(outputFile)
            Result.success(workDataOf(KEY_FILE_NAME to fileName))
        } catch (e: Exception) {
            tempFile.delete()
            Result.retry()
        }
    }

    companion object {
        const val KEY_DOWNLOAD_URL = "download_url"
        const val KEY_FILE_NAME = "file_name"
        const val KEY_PROGRESS = "progress"
        const val KEY_ERROR = "error"
    }
}
```

**Step 2: Add OkHttpClient provider to AppModule**

Add to `di/AppModule.kt`:

```kotlin
    @Provides
    @Singleton
    fun provideOkHttpClient(): OkHttpClient {
        return OkHttpClient.Builder()
            .connectTimeout(30, java.util.concurrent.TimeUnit.SECONDS)
            .readTimeout(5, java.util.concurrent.TimeUnit.MINUTES)
            .writeTimeout(30, java.util.concurrent.TimeUnit.SECONDS)
            .build()
    }
```

**Step 3: Initialize WorkManager with Hilt in the Application class**

Update `LocalLiteApp.kt`:

```kotlin
package com.carthigan.locallite

import android.app.Application
import androidx.hilt.work.HiltWorkerFactory
import androidx.work.Configuration
import dagger.hilt.android.HiltAndroidApp
import javax.inject.Inject

@HiltAndroidApp
class LocalLiteApp : Application(), Configuration.Provider {

    @Inject
    lateinit var workerFactory: HiltWorkerFactory

    override val workManagerConfiguration: Configuration
        get() = Configuration.Builder()
            .setWorkerFactory(workerFactory)
            .build()
}
```

**Step 4: Disable default WorkManager initializer in AndroidManifest.xml**

Add inside the `<application>` tag:

```xml
        <provider
            android:name="androidx.startup.InitializationProvider"
            android:authorities="${applicationId}.androidx-startup"
            android:exported="false"
            tools:node="merge">
            <meta-data
                android:name="androidx.work.WorkManagerInitializer"
                android:value="androidx.startup"
                tools:node="remove" />
        </provider>
```

**Step 5: Verify build**

Run: `./gradlew assembleDebug`
Expected: BUILD SUCCESSFUL

**Step 6: Commit**

```bash
git add -A
git commit -m "feat: add ModelDownloadWorker with OkHttp and Hilt WorkManager integration"
```

---

## Task 9: Settings & Preferences

**Files:**
- Create: `app/src/main/java/com/carthigan/locallite/data/local/PreferencesManager.kt`

**Step 1: Create PreferencesManager using DataStore or SharedPreferences**

Using SharedPreferences via Hilt for simplicity:

```kotlin
// data/local/PreferencesManager.kt
package com.carthigan.locallite.data.local

import android.content.Context
import android.content.SharedPreferences
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class PreferencesManager @Inject constructor(
    @ApplicationContext context: Context
) {
    private val prefs: SharedPreferences =
        context.getSharedPreferences("local_lite_prefs", Context.MODE_PRIVATE)

    var temperature: Float
        get() = prefs.getFloat(KEY_TEMPERATURE, 0.7f)
        set(value) = prefs.edit().putFloat(KEY_TEMPERATURE, value).apply()

    var maxTokens: Int
        get() = prefs.getInt(KEY_MAX_TOKENS, 1024)
        set(value) = prefs.edit().putInt(KEY_MAX_TOKENS, value).apply()

    var systemPrompt: String
        get() = prefs.getString(KEY_SYSTEM_PROMPT, DEFAULT_SYSTEM_PROMPT) ?: DEFAULT_SYSTEM_PROMPT
        set(value) = prefs.edit().putString(KEY_SYSTEM_PROMPT, value).apply()

    var lastModelId: String?
        get() = prefs.getString(KEY_LAST_MODEL, null)
        set(value) = prefs.edit().putString(KEY_LAST_MODEL, value).apply()

    companion object {
        private const val KEY_TEMPERATURE = "temperature"
        private const val KEY_MAX_TOKENS = "max_tokens"
        private const val KEY_SYSTEM_PROMPT = "system_prompt"
        private const val KEY_LAST_MODEL = "last_model"
        const val DEFAULT_SYSTEM_PROMPT = "You are a helpful assistant."
    }
}
```

**Step 2: Verify build**

Run: `./gradlew assembleDebug`
Expected: BUILD SUCCESSFUL

**Step 3: Commit**

```bash
git add -A
git commit -m "feat: add PreferencesManager for temperature, max tokens, and system prompt"
```

---

## Task 10: Navigation Setup

**Files:**
- Create: `app/src/main/java/com/carthigan/locallite/navigation/NavGraph.kt`
- Modify: `app/src/main/java/com/carthigan/locallite/MainActivity.kt`

**Step 1: Create NavGraph with route definitions**

```kotlin
// navigation/NavGraph.kt
package com.carthigan.locallite.navigation

import androidx.compose.runtime.Composable
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import kotlinx.serialization.Serializable

// Type-safe route definitions
@Serializable
object ConversationListRoute

@Serializable
data class ChatRoute(val conversationId: String? = null)

@Serializable
object SettingsRoute

@Composable
fun LocalLiteNavGraph(
    navController: NavHostController = rememberNavController()
) {
    NavHost(
        navController = navController,
        startDestination = ConversationListRoute
    ) {
        composable<ConversationListRoute> {
            // Placeholder — will be replaced in Task 13
            androidx.compose.material3.Text("Conversation List")
        }
        composable<ChatRoute> {
            // Placeholder — will be replaced in Task 12
            androidx.compose.material3.Text("Chat")
        }
        composable<SettingsRoute> {
            // Placeholder — will be replaced in Task 14
            androidx.compose.material3.Text("Settings")
        }
    }
}
```

**Step 2: Wire NavGraph into MainActivity**

```kotlin
// MainActivity.kt
package com.carthigan.locallite

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import com.carthigan.locallite.navigation.LocalLiteNavGraph
import com.carthigan.locallite.ui.theme.LocalLiteTheme
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            LocalLiteTheme {
                Surface(modifier = Modifier.fillMaxSize()) {
                    LocalLiteNavGraph()
                }
            }
        }
    }
}
```

**Step 3: Verify build**

Run: `./gradlew assembleDebug`
Expected: BUILD SUCCESSFUL

**Step 4: Commit**

```bash
git add -A
git commit -m "feat: add Compose Navigation with type-safe routes for all 3 screens"
```

---

## Task 11: Chat ViewModel

**Files:**
- Create: `app/src/main/java/com/carthigan/locallite/ui/chat/ChatViewModel.kt`

**Step 1: Create the ChatViewModel**

This is the core ViewModel that orchestrates inference, persistence, and UI state. It mirrors the iOS `ChatViewModel.swift`.

```kotlin
// ui/chat/ChatViewModel.kt
package com.carthigan.locallite.ui.chat

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.carthigan.locallite.data.local.PreferencesManager
import com.carthigan.locallite.data.model.AppModel
import com.carthigan.locallite.data.model.ChatMessage
import com.carthigan.locallite.data.model.Conversation
import com.carthigan.locallite.data.model.Role
import com.carthigan.locallite.data.repository.ChatRepository
import com.carthigan.locallite.inference.GenerationToken
import com.carthigan.locallite.inference.ModelManager
import com.carthigan.locallite.inference.ModelState
import com.carthigan.locallite.navigation.ChatRoute
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class ChatUiState(
    val messages: List<ChatMessage> = emptyList(),
    val isGenerating: Boolean = false,
    val errorMessage: String? = null,
    val conversationId: String? = null
)

@HiltViewModel
class ChatViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val repository: ChatRepository,
    private val modelManager: ModelManager,
    private val preferences: PreferencesManager
) : ViewModel() {

    private val chatRoute: ChatRoute = savedStateHandle.toRoute()

    private val _uiState = MutableStateFlow(ChatUiState())
    val uiState: StateFlow<ChatUiState> = _uiState.asStateFlow()

    val modelState: StateFlow<ModelState> = modelManager.modelState
    val currentModel: StateFlow<AppModel?> = modelManager.currentModel

    private var generationJob: Job? = null
    private var conversationId: String? = chatRoute.conversationId

    init {
        // Load existing conversation if navigated with an ID
        chatRoute.conversationId?.let { id ->
            viewModelScope.launch {
                repository.getMessages(id).collect { messages ->
                    _uiState.update { it.copy(messages = messages, conversationId = id) }
                }
            }
        }

        // Try to load the last used model
        val lastModelId = preferences.lastModelId
        if (lastModelId != null) {
            val model = try { AppModel.valueOf(lastModelId) } catch (_: Exception) { null }
            if (model != null && modelManager.isModelDownloaded(model)) {
                viewModelScope.launch {
                    modelManager.loadModel(model, preferences.temperature)
                }
            }
        }
    }

    fun sendMessage(text: String, imageUri: String? = null) {
        val trimmed = text.trim()
        if (trimmed.isEmpty() && imageUri == null) return
        if (_uiState.value.isGenerating) return

        viewModelScope.launch {
            // Create conversation if this is the first message
            if (conversationId == null) {
                val conversation = Conversation(
                    title = trimmed.take(50),
                    modelId = currentModel.value?.name ?: ""
                )
                repository.createConversation(conversation)
                conversationId = conversation.id
                _uiState.update { it.copy(conversationId = conversation.id) }
            }

            val convId = conversationId ?: return@launch

            // Insert user message
            val userMessage = ChatMessage(
                conversationId = convId,
                role = Role.USER,
                content = trimmed,
                imageUri = imageUri
            )
            repository.insertMessage(userMessage)

            // Update conversation timestamp
            repository.getConversation(convId)?.let { conv ->
                repository.updateConversation(conv.copy(updatedAt = System.currentTimeMillis()))
            }

            // Refresh messages from DB
            refreshMessages(convId)

            // Start generation
            generate(convId)
        }
    }

    private fun generate(convId: String) {
        generationJob = viewModelScope.launch {
            _uiState.update { it.copy(isGenerating = true, errorMessage = null) }

            // Build the prompt using chat template
            val messages = repository.getMessagesOnce(convId)
            val prompt = buildPrompt(messages)

            // Insert placeholder assistant message
            val assistantMessage = ChatMessage(
                conversationId = convId,
                role = Role.ASSISTANT,
                content = ""
            )
            repository.insertMessage(assistantMessage)
            refreshMessages(convId)

            val contentBuilder = StringBuilder()
            var lastTps: Float? = null

            try {
                modelManager.currentModel.value ?: run {
                    updateAssistantMessage(assistantMessage, "Error: No model loaded", null)
                    _uiState.update { it.copy(isGenerating = false) }
                    return@launch
                }

                val inferenceEngine = modelManager.let {
                    // Access the engine via the manager — generate from engine directly
                    // We need the engine reference, let's get it from the flow
                    return@let null
                }

                // Use modelManager's inferenceEngine directly
                // The InferenceEngine is injected into ModelManager, and we need to call generate on it
                // For now, we access it through a method we'll add to ModelManager
                val tokenFlow = modelManager.generate(prompt, preferences.maxTokens)

                tokenFlow.collect { token ->
                    when (token) {
                        is GenerationToken.Token -> {
                            contentBuilder.append(token.text)
                            updateAssistantMessage(assistantMessage, contentBuilder.toString(), lastTps)
                            refreshMessages(convId)
                        }
                        is GenerationToken.Stats -> {
                            lastTps = token.stats.tokensPerSecond
                        }
                        is GenerationToken.Done -> {
                            updateAssistantMessage(assistantMessage, contentBuilder.toString(), lastTps)
                            refreshMessages(convId)
                        }
                    }
                }
            } catch (e: Exception) {
                val errorContent = if (contentBuilder.isEmpty()) {
                    "Error: ${e.message}"
                } else {
                    contentBuilder.toString()
                }
                updateAssistantMessage(assistantMessage, errorContent, lastTps)
                _uiState.update { it.copy(errorMessage = e.message) }
            }

            refreshMessages(convId)
            _uiState.update { it.copy(isGenerating = false) }
        }
    }

    fun stopGeneration() {
        generationJob?.cancel()
        generationJob = null
        modelManager.stopGeneration()
        _uiState.update { it.copy(isGenerating = false) }
    }

    fun switchModel(model: AppModel) {
        viewModelScope.launch {
            stopGeneration()
            modelManager.switchModel(model, preferences.temperature)
            preferences.lastModelId = model.name
        }
    }

    fun clearError() {
        _uiState.update { it.copy(errorMessage = null) }
    }

    private suspend fun updateAssistantMessage(
        original: ChatMessage,
        content: String,
        tps: Float?
    ) {
        repository.updateMessage(original.copy(content = content, tokensPerSecond = tps))
    }

    private suspend fun refreshMessages(convId: String) {
        val messages = repository.getMessagesOnce(convId)
        _uiState.update { it.copy(messages = messages) }
    }

    private fun buildPrompt(messages: List<ChatMessage>): String {
        val sb = StringBuilder()
        sb.appendLine("<|im_start|>system")
        sb.appendLine(preferences.systemPrompt)
        sb.appendLine("<|im_end|>")

        for (msg in messages) {
            when (msg.role) {
                Role.USER -> {
                    sb.appendLine("<|im_start|>user")
                    sb.appendLine(msg.content)
                    sb.appendLine("<|im_end|>")
                }
                Role.ASSISTANT -> {
                    if (msg.content.isNotEmpty()) {
                        sb.appendLine("<|im_start|>assistant")
                        sb.appendLine(msg.content)
                        sb.appendLine("<|im_end|>")
                    }
                }
                Role.SYSTEM -> { /* Already added above */ }
            }
        }

        sb.appendLine("<|im_start|>assistant")
        return sb.toString()
    }
}
```

**Step 2: Add `generate` and `stopGeneration` passthrough to ModelManager**

Add these methods to `inference/ModelManager.kt`:

```kotlin
    /**
     * Generate text using the currently loaded model.
     */
    fun generate(prompt: String, maxTokens: Int): Flow<GenerationToken> {
        return inferenceEngine.generate(prompt, maxTokens)
    }

    /**
     * Stop any active generation.
     */
    fun stopGeneration() {
        inferenceEngine.stop()
    }
```

Add the import to ModelManager:
```kotlin
import kotlinx.coroutines.flow.Flow
```

**Step 3: Verify build**

Run: `./gradlew assembleDebug`
Expected: BUILD SUCCESSFUL

**Step 4: Commit**

```bash
git add -A
git commit -m "feat: add ChatViewModel with streaming generation, prompt building, and conversation persistence"
```

---

## Task 12: Chat UI Components

**Files:**
- Create: `app/src/main/java/com/carthigan/locallite/ui/chat/ChatBubble.kt`
- Create: `app/src/main/java/com/carthigan/locallite/ui/chat/ThinkingBlock.kt`
- Create: `app/src/main/java/com/carthigan/locallite/ui/chat/MessageInput.kt`
- Create: `app/src/main/java/com/carthigan/locallite/ui/chat/ChatScreen.kt`

**Step 1: Create ThinkingBlock composable**

```kotlin
// ui/chat/ThinkingBlock.kt
package com.carthigan.locallite.ui.chat

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.unit.dp

@Composable
fun ThinkingBlock(
    thinking: String?,
    isActivelyThinking: Boolean,
    modifier: Modifier = Modifier
) {
    var expanded by remember { mutableStateOf(isActivelyThinking) }

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(10.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.clickable { expanded = !expanded }
            ) {
                if (isActivelyThinking) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(14.dp),
                        strokeWidth = 2.dp
                    )
                } else {
                    Icon(
                        imageVector = if (expanded) Icons.Default.ExpandMore else Icons.Default.ChevronRight,
                        contentDescription = if (expanded) "Collapse" else "Expand",
                        modifier = Modifier.size(14.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = if (isActivelyThinking) "Thinking..." else "Thought process",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            AnimatedVisibility(visible = expanded || isActivelyThinking) {
                if (!thinking.isNullOrEmpty()) {
                    Text(
                        text = thinking,
                        style = MaterialTheme.typography.bodySmall,
                        fontStyle = FontStyle.Italic,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }
            }
        }
    }
}
```

**Step 2: Create ChatBubble composable**

```kotlin
// ui/chat/ChatBubble.kt
package com.carthigan.locallite.ui.chat

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.carthigan.locallite.data.model.ChatMessage
import com.carthigan.locallite.data.model.Role

@Composable
fun ChatBubble(
    message: ChatMessage,
    modifier: Modifier = Modifier
) {
    val isUser = message.role == Role.USER
    val (thinking, visible) = message.parsedContent()
    val isActivelyThinking = message.isThinking
    val maxWidth = (LocalConfiguration.current.screenWidthDp * 0.78).dp

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 2.dp),
        horizontalArrangement = if (isUser) Arrangement.End else Arrangement.Start
    ) {
        if (isUser) Spacer(modifier = Modifier.weight(1f))

        Column(
            modifier = Modifier.widthIn(max = maxWidth),
            horizontalAlignment = if (isUser) Alignment.End else Alignment.Start
        ) {
            // Image attachment
            message.imageUri?.let { uri ->
                AsyncImage(
                    model = uri,
                    contentDescription = "Attached image",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .heightIn(max = 200.dp)
                        .widthIn(max = 200.dp)
                        .clip(RoundedCornerShape(12.dp))
                )
            }

            // Thinking block (assistant only)
            if (!isUser && (isActivelyThinking || thinking != null)) {
                ThinkingBlock(
                    thinking = thinking,
                    isActivelyThinking = isActivelyThinking
                )
            }

            // Visible content
            if (visible.isNotEmpty()) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = if (isUser)
                        MaterialTheme.colorScheme.primary
                    else
                        MaterialTheme.colorScheme.surfaceVariant
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text(
                            text = visible,
                            color = if (isUser)
                                MaterialTheme.colorScheme.onPrimary
                            else
                                MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        // Tokens per second
                        message.tokensPerSecond?.let { tps ->
                            Text(
                                text = "%.1f tok/s".format(tps),
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isUser)
                                    MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.7f)
                                else
                                    MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                                modifier = Modifier.padding(top = 4.dp)
                            )
                        }
                    }
                }
            }
        }

        if (!isUser) Spacer(modifier = Modifier.weight(1f))
    }
}
```

**Step 3: Create MessageInput composable**

```kotlin
// ui/chat/MessageInput.kt
package com.carthigan.locallite.ui.chat

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage

@Composable
fun MessageInput(
    text: String,
    onTextChange: (String) -> Unit,
    onSend: () -> Unit,
    onStop: () -> Unit,
    onPickImage: () -> Unit,
    onClearImage: () -> Unit,
    imageUri: String?,
    isGenerating: Boolean,
    showImagePicker: Boolean,
    modifier: Modifier = Modifier
) {
    Surface(
        tonalElevation = 2.dp,
        modifier = modifier.fillMaxWidth()
    ) {
        Column {
            // Image preview
            if (imageUri != null) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    AsyncImage(
                        model = imageUri,
                        contentDescription = "Selected image",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(60.dp)
                            .clip(RoundedCornerShape(8.dp))
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    IconButton(
                        onClick = onClearImage,
                        modifier = Modifier.size(24.dp)
                    ) {
                        Icon(
                            Icons.Default.Close,
                            contentDescription = "Remove image",
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 8.dp),
                verticalAlignment = Alignment.Bottom
            ) {
                // Photo picker button
                if (showImagePicker) {
                    IconButton(onClick = onPickImage) {
                        Icon(
                            Icons.Default.AddPhotoAlternate,
                            contentDescription = "Add image",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }

                // Text field
                TextField(
                    value = text,
                    onValueChange = onTextChange,
                    placeholder = { Text("Message...") },
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(max = 120.dp),
                    shape = RoundedCornerShape(24.dp),
                    colors = TextFieldDefaults.colors(
                        focusedIndicatorColor = Color.Transparent,
                        unfocusedIndicatorColor = Color.Transparent,
                        disabledIndicatorColor = Color.Transparent
                    ),
                    maxLines = 5
                )

                Spacer(modifier = Modifier.width(4.dp))

                // Send / Stop button
                if (isGenerating) {
                    IconButton(onClick = onStop) {
                        Icon(
                            Icons.Default.Stop,
                            contentDescription = "Stop generation",
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(28.dp)
                        )
                    }
                } else {
                    IconButton(
                        onClick = onSend,
                        enabled = text.isNotBlank() || imageUri != null
                    ) {
                        Icon(
                            Icons.AutoMirrored.Filled.Send,
                            contentDescription = "Send message",
                            tint = if (text.isNotBlank() || imageUri != null)
                                MaterialTheme.colorScheme.primary
                            else
                                MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f),
                            modifier = Modifier.size(28.dp)
                        )
                    }
                }
            }
        }
    }
}
```

**Step 4: Create ChatScreen**

```kotlin
// ui/chat/ChatScreen.kt
package com.carthigan.locallite.ui.chat

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.carthigan.locallite.data.model.AppModel
import com.carthigan.locallite.inference.ModelState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChatScreen(
    onNavigateBack: () -> Unit,
    viewModel: ChatViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    val modelState by viewModel.modelState.collectAsState()
    val currentModel by viewModel.currentModel.collectAsState()

    var messageText by remember { mutableStateOf("") }
    var selectedImageUri by remember { mutableStateOf<Uri?>(null) }
    var showModelMenu by remember { mutableStateOf(false) }

    val listState = rememberLazyListState()

    // Auto-scroll to bottom on new messages
    LaunchedEffect(uiState.messages.size, uiState.messages.lastOrNull()?.content) {
        if (uiState.messages.isNotEmpty()) {
            listState.animateScrollToItem(uiState.messages.size - 1)
        }
    }

    // Photo picker
    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri -> selectedImageUri = uri }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    // Model selector dropdown
                    Box {
                        TextButton(onClick = { showModelMenu = true }) {
                            Text(
                                text = currentModel?.displayName ?: "No Model",
                                style = MaterialTheme.typography.titleMedium
                            )
                            Icon(Icons.Default.ArrowDropDown, contentDescription = "Select model")
                        }
                        DropdownMenu(
                            expanded = showModelMenu,
                            onDismissRequest = { showModelMenu = false }
                        ) {
                            AppModel.entries.forEach { model ->
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            model.displayName,
                                            color = if (model == currentModel)
                                                MaterialTheme.colorScheme.primary
                                            else
                                                MaterialTheme.colorScheme.onSurface
                                        )
                                    },
                                    onClick = {
                                        showModelMenu = false
                                        viewModel.switchModel(model)
                                    }
                                )
                            }
                        }
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        },
        bottomBar = {
            MessageInput(
                text = messageText,
                onTextChange = { messageText = it },
                onSend = {
                    viewModel.sendMessage(messageText, selectedImageUri?.toString())
                    messageText = ""
                    selectedImageUri = null
                },
                onStop = { viewModel.stopGeneration() },
                onPickImage = {
                    photoPickerLauncher.launch(
                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                    )
                },
                onClearImage = { selectedImageUri = null },
                imageUri = selectedImageUri?.toString(),
                isGenerating = uiState.isGenerating,
                showImagePicker = currentModel?.supportsVision == true,
                modifier = Modifier.imePadding()
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            // Model loading progress
            when (val state = modelState) {
                is ModelState.Loading -> {
                    LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                    Text(
                        text = state.progress,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
                    )
                }
                is ModelState.Error -> {
                    Text(
                        text = state.message,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
                    )
                }
                else -> {}
            }

            // Error message
            uiState.errorMessage?.let { error ->
                Text(
                    text = error,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
                )
            }

            // Messages
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(vertical = 8.dp)
            ) {
                items(uiState.messages, key = { it.id }) { message ->
                    ChatBubble(message = message)
                }
            }
        }
    }
}
```

**Step 5: Verify build**

Run: `./gradlew assembleDebug`
Expected: BUILD SUCCESSFUL

**Step 6: Commit**

```bash
git add -A
git commit -m "feat: add Chat UI (ChatScreen, ChatBubble, ThinkingBlock, MessageInput)"
```

---

## Task 13: Conversation List Screen

**Files:**
- Create: `app/src/main/java/com/carthigan/locallite/ui/conversations/ConversationListViewModel.kt`
- Create: `app/src/main/java/com/carthigan/locallite/ui/conversations/ConversationListScreen.kt`

**Step 1: Create ConversationListViewModel**

```kotlin
// ui/conversations/ConversationListViewModel.kt
package com.carthigan.locallite.ui.conversations

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.carthigan.locallite.data.model.Conversation
import com.carthigan.locallite.data.repository.ChatRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class ConversationListViewModel @Inject constructor(
    private val repository: ChatRepository
) : ViewModel() {

    val conversations: StateFlow<List<Conversation>> = repository
        .getAllConversations()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun deleteConversation(conversation: Conversation) {
        viewModelScope.launch {
            repository.deleteConversation(conversation.id)
        }
    }
}
```

**Step 2: Create ConversationListScreen**

```kotlin
// ui/conversations/ConversationListScreen.kt
package com.carthigan.locallite.ui.conversations

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.carthigan.locallite.data.model.AppModel
import com.carthigan.locallite.data.model.Conversation
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ConversationListScreen(
    onNavigateToChat: (conversationId: String?) -> Unit,
    onNavigateToSettings: () -> Unit,
    viewModel: ConversationListViewModel = hiltViewModel()
) {
    val conversations by viewModel.conversations.collectAsState()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Local Lite") },
                actions = {
                    IconButton(onClick = onNavigateToSettings) {
                        Icon(Icons.Default.Settings, contentDescription = "Settings")
                    }
                }
            )
        },
        floatingActionButton = {
            FloatingActionButton(onClick = { onNavigateToChat(null) }) {
                Icon(Icons.Default.Add, contentDescription = "New Chat")
            }
        }
    ) { paddingValues ->
        if (conversations.isEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "No conversations yet",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Tap + to start a new chat",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
            ) {
                items(conversations, key = { it.id }) { conversation ->
                    val dismissState = rememberSwipeToDismissBoxState(
                        confirmValueChange = { value ->
                            if (value == SwipeToDismissBoxValue.EndToStart) {
                                viewModel.deleteConversation(conversation)
                                true
                            } else false
                        }
                    )

                    SwipeToDismissBox(
                        state = dismissState,
                        backgroundContent = {
                            Row(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(horizontal = 16.dp),
                                horizontalArrangement = Arrangement.End,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    Icons.Default.Delete,
                                    contentDescription = "Delete",
                                    tint = MaterialTheme.colorScheme.error
                                )
                            }
                        }
                    ) {
                        ConversationItem(
                            conversation = conversation,
                            onClick = { onNavigateToChat(conversation.id) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ConversationItem(
    conversation: Conversation,
    onClick: () -> Unit
) {
    val dateFormat = SimpleDateFormat("MMM d, h:mm a", Locale.getDefault())

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp)
            .clickable(onClick = onClick)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = conversation.title,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = dateFormat.format(Date(conversation.updatedAt)),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = AppModel.entries.find { it.name == conversation.modelId }?.displayName
                    ?: conversation.modelId,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
```

**Step 3: Verify build**

Run: `./gradlew assembleDebug`
Expected: BUILD SUCCESSFUL

**Step 4: Commit**

```bash
git add -A
git commit -m "feat: add ConversationList screen with swipe-to-delete and empty state"
```

---

## Task 14: Settings Screen

**Files:**
- Create: `app/src/main/java/com/carthigan/locallite/ui/settings/SettingsViewModel.kt`
- Create: `app/src/main/java/com/carthigan/locallite/ui/settings/SettingsScreen.kt`

**Step 1: Create SettingsViewModel**

```kotlin
// ui/settings/SettingsViewModel.kt
package com.carthigan.locallite.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkInfo
import androidx.work.WorkManager
import androidx.work.workDataOf
import com.carthigan.locallite.data.local.PreferencesManager
import com.carthigan.locallite.data.model.AppModel
import com.carthigan.locallite.inference.ModelManager
import com.carthigan.locallite.worker.ModelDownloadWorker
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class ModelDownloadState(
    val model: AppModel,
    val isDownloaded: Boolean,
    val isDownloading: Boolean = false,
    val progress: Int = 0,
    val error: String? = null
)

data class SettingsUiState(
    val temperature: Float = 0.7f,
    val maxTokens: Int = 1024,
    val systemPrompt: String = PreferencesManager.DEFAULT_SYSTEM_PROMPT,
    val models: List<ModelDownloadState> = emptyList()
)

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val preferences: PreferencesManager,
    private val modelManager: ModelManager,
    private val workManager: WorkManager
) : ViewModel() {

    private val _uiState = MutableStateFlow(SettingsUiState())
    val uiState: StateFlow<SettingsUiState> = _uiState.asStateFlow()

    init {
        loadSettings()
    }

    private fun loadSettings() {
        _uiState.update {
            it.copy(
                temperature = preferences.temperature,
                maxTokens = preferences.maxTokens,
                systemPrompt = preferences.systemPrompt,
                models = AppModel.entries.map { model ->
                    ModelDownloadState(
                        model = model,
                        isDownloaded = modelManager.isModelDownloaded(model)
                    )
                }
            )
        }
    }

    fun updateTemperature(value: Float) {
        preferences.temperature = value
        _uiState.update { it.copy(temperature = value) }
    }

    fun updateMaxTokens(value: Int) {
        preferences.maxTokens = value
        _uiState.update { it.copy(maxTokens = value) }
    }

    fun updateSystemPrompt(value: String) {
        preferences.systemPrompt = value
        _uiState.update { it.copy(systemPrompt = value) }
    }

    fun downloadModel(model: AppModel) {
        if (model.downloadUrl.isEmpty()) {
            _uiState.update { state ->
                state.copy(models = state.models.map {
                    if (it.model == model) it.copy(error = "Download URL not configured yet")
                    else it
                })
            }
            return
        }

        val workRequest = OneTimeWorkRequestBuilder<ModelDownloadWorker>()
            .setInputData(
                workDataOf(
                    ModelDownloadWorker.KEY_DOWNLOAD_URL to model.downloadUrl,
                    ModelDownloadWorker.KEY_FILE_NAME to model.fileName
                )
            )
            .addTag("download_${model.name}")
            .build()

        workManager.enqueueUniqueWork(
            "download_${model.name}",
            ExistingWorkPolicy.KEEP,
            workRequest
        )

        // Update UI to show downloading
        _uiState.update { state ->
            state.copy(models = state.models.map {
                if (it.model == model) it.copy(isDownloading = true, progress = 0, error = null)
                else it
            })
        }

        // Observe download progress
        viewModelScope.launch {
            workManager.getWorkInfoByIdFlow(workRequest.id).collect { workInfo ->
                when (workInfo?.state) {
                    WorkInfo.State.RUNNING -> {
                        val progress = workInfo.progress.getInt(ModelDownloadWorker.KEY_PROGRESS, 0)
                        _uiState.update { state ->
                            state.copy(models = state.models.map {
                                if (it.model == model) it.copy(progress = progress)
                                else it
                            })
                        }
                    }
                    WorkInfo.State.SUCCEEDED -> {
                        _uiState.update { state ->
                            state.copy(models = state.models.map {
                                if (it.model == model) it.copy(
                                    isDownloaded = true,
                                    isDownloading = false,
                                    progress = 100
                                )
                                else it
                            })
                        }
                    }
                    WorkInfo.State.FAILED -> {
                        val error = workInfo.outputData.getString(ModelDownloadWorker.KEY_ERROR)
                            ?: "Download failed"
                        _uiState.update { state ->
                            state.copy(models = state.models.map {
                                if (it.model == model) it.copy(
                                    isDownloading = false,
                                    error = error
                                )
                                else it
                            })
                        }
                    }
                    else -> {}
                }
            }
        }
    }

    fun deleteModel(model: AppModel) {
        viewModelScope.launch {
            modelManager.deleteModel(model)
            _uiState.update { state ->
                state.copy(models = state.models.map {
                    if (it.model == model) it.copy(isDownloaded = false)
                    else it
                })
            }
        }
    }
}
```

**Step 2: Add WorkManager provider to AppModule**

Add to `di/AppModule.kt`:

```kotlin
    @Provides
    @Singleton
    fun provideWorkManager(@ApplicationContext context: Context): WorkManager {
        return WorkManager.getInstance(context)
    }
```

Add the import:
```kotlin
import androidx.work.WorkManager
```

**Step 3: Create SettingsScreen**

```kotlin
// ui/settings/SettingsScreen.kt
package com.carthigan.locallite.ui.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    onNavigateBack: () -> Unit,
    viewModel: SettingsViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Settings") },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .verticalScroll(rememberScrollState())
                .padding(16.dp)
        ) {
            // --- Inference Settings ---
            Text(
                text = "Inference",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary
            )
            Spacer(modifier = Modifier.height(12.dp))

            // Temperature
            Text("Temperature: %.1f".format(uiState.temperature))
            Slider(
                value = uiState.temperature,
                onValueChange = { viewModel.updateTemperature(it) },
                valueRange = 0f..2f,
                steps = 19
            )
            Spacer(modifier = Modifier.height(8.dp))

            // Max tokens
            Text("Max Tokens: ${uiState.maxTokens}")
            Slider(
                value = uiState.maxTokens.toFloat(),
                onValueChange = { viewModel.updateMaxTokens(it.roundToInt()) },
                valueRange = 128f..4096f,
                steps = 30
            )
            Spacer(modifier = Modifier.height(8.dp))

            // System prompt
            OutlinedTextField(
                value = uiState.systemPrompt,
                onValueChange = { viewModel.updateSystemPrompt(it) },
                label = { Text("System Prompt") },
                modifier = Modifier.fillMaxWidth(),
                minLines = 3,
                maxLines = 6
            )

            Spacer(modifier = Modifier.height(24.dp))
            HorizontalDivider()
            Spacer(modifier = Modifier.height(16.dp))

            // --- Model Management ---
            Text(
                text = "Model Management",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary
            )
            Spacer(modifier = Modifier.height(12.dp))

            uiState.models.forEach { modelState ->
                ModelCard(
                    state = modelState,
                    onDownload = { viewModel.downloadModel(modelState.model) },
                    onDelete = { viewModel.deleteModel(modelState.model) }
                )
                Spacer(modifier = Modifier.height(8.dp))
            }

            Spacer(modifier = Modifier.height(24.dp))
            HorizontalDivider()
            Spacer(modifier = Modifier.height(16.dp))

            // --- App Info ---
            Text(
                text = "About",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "Local Lite v1.0",
                style = MaterialTheme.typography.bodyMedium
            )
            Text(
                text = "On-device LLM inference powered by ExecuTorch",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun ModelCard(
    state: ModelDownloadState,
    onDownload: () -> Unit,
    onDelete: () -> Unit
) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = state.model.displayName,
                        style = MaterialTheme.typography.titleSmall
                    )
                    Text(
                        text = "${state.model.paramCount} params • ${state.model.sizeOnDisk}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                if (state.isDownloaded) {
                    IconButton(onClick = onDelete) {
                        Icon(
                            Icons.Default.Delete,
                            contentDescription = "Delete model",
                            tint = MaterialTheme.colorScheme.error
                        )
                    }
                } else if (!state.isDownloading) {
                    IconButton(onClick = onDownload) {
                        Icon(
                            Icons.Default.Download,
                            contentDescription = "Download model",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }

            if (state.isDownloading) {
                Spacer(modifier = Modifier.height(8.dp))
                LinearProgressIndicator(
                    progress = { state.progress / 100f },
                    modifier = Modifier.fillMaxWidth()
                )
                Text(
                    text = "Downloading... ${state.progress}%",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }

            state.error?.let { error ->
                Text(
                    text = error,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }

            if (state.isDownloaded) {
                Text(
                    text = "Downloaded",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }
        }
    }
}
```

**Step 4: Verify build**

Run: `./gradlew assembleDebug`
Expected: BUILD SUCCESSFUL

**Step 5: Commit**

```bash
git add -A
git commit -m "feat: add Settings screen with model management, temperature, max tokens, and system prompt"
```

---

## Task 15: Wire Navigation to Real Screens

**Files:**
- Modify: `app/src/main/java/com/carthigan/locallite/navigation/NavGraph.kt`

**Step 1: Replace placeholder composables with real screens**

```kotlin
// navigation/NavGraph.kt
package com.carthigan.locallite.navigation

import androidx.compose.runtime.Composable
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.carthigan.locallite.ui.chat.ChatScreen
import com.carthigan.locallite.ui.conversations.ConversationListScreen
import com.carthigan.locallite.ui.settings.SettingsScreen
import kotlinx.serialization.Serializable

@Serializable
object ConversationListRoute

@Serializable
data class ChatRoute(val conversationId: String? = null)

@Serializable
object SettingsRoute

@Composable
fun LocalLiteNavGraph(
    navController: NavHostController = rememberNavController()
) {
    NavHost(
        navController = navController,
        startDestination = ConversationListRoute
    ) {
        composable<ConversationListRoute> {
            ConversationListScreen(
                onNavigateToChat = { conversationId ->
                    navController.navigate(ChatRoute(conversationId))
                },
                onNavigateToSettings = {
                    navController.navigate(SettingsRoute)
                }
            )
        }
        composable<ChatRoute> {
            ChatScreen(
                onNavigateBack = { navController.popBackStack() }
            )
        }
        composable<SettingsRoute> {
            SettingsScreen(
                onNavigateBack = { navController.popBackStack() }
            )
        }
    }
}
```

**Step 2: Verify build**

Run: `./gradlew assembleDebug`
Expected: BUILD SUCCESSFUL

**Step 3: Commit**

```bash
git add -A
git commit -m "feat: wire navigation to real screens (ConversationList, Chat, Settings)"
```

---

## Task 16: Lifecycle Handling (Background/Foreground)

**Files:**
- Modify: `app/src/main/java/com/carthigan/locallite/MainActivity.kt`

**Step 1: Add lifecycle observer for model release/reload**

```kotlin
// MainActivity.kt
package com.carthigan.locallite

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import com.carthigan.locallite.inference.ModelManager
import com.carthigan.locallite.data.local.PreferencesManager
import com.carthigan.locallite.navigation.LocalLiteNavGraph
import com.carthigan.locallite.ui.theme.LocalLiteTheme
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    @Inject
    lateinit var modelManager: ModelManager

    @Inject
    lateinit var preferences: PreferencesManager

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        lifecycle.addObserver(object : DefaultLifecycleObserver {
            override fun onStop(owner: LifecycleOwner) {
                // Release model when app goes to background
                modelManager.releaseModel()
            }

            override fun onStart(owner: LifecycleOwner) {
                // Reload last model when app returns to foreground
                val lastModelId = preferences.lastModelId ?: return
                val model = try {
                    com.carthigan.locallite.data.model.AppModel.valueOf(lastModelId)
                } catch (_: Exception) { return }

                if (modelManager.isModelDownloaded(model)) {
                    CoroutineScope(Dispatchers.Main).launch {
                        modelManager.loadModel(model, preferences.temperature)
                    }
                }
            }
        })

        setContent {
            LocalLiteTheme {
                Surface(modifier = Modifier.fillMaxSize()) {
                    LocalLiteNavGraph()
                }
            }
        }
    }
}
```

**Step 2: Verify build**

Run: `./gradlew assembleDebug`
Expected: BUILD SUCCESSFUL

**Step 3: Commit**

```bash
git add -A
git commit -m "feat: add lifecycle handling to release model on background and reload on foreground"
```

---

## Task 17: Final Integration Test & Polish

**Step 1: Run full build**

Run: `./gradlew clean assembleDebug`
Expected: BUILD SUCCESSFUL

**Step 2: Run all unit tests**

Run: `./gradlew :app:testDebugUnitTest`
Expected: All tests PASS

**Step 3: Verify APK can be installed on an emulator/device**

Run: `./gradlew installDebug` (requires connected device or emulator)
Expected: App installs and launches showing the Conversation List screen

**Step 4: Manual verification checklist**

- [ ] App launches to empty Conversation List with "No conversations yet" message
- [ ] Settings gear icon navigates to Settings screen
- [ ] Settings shows Temperature slider, Max Tokens slider, System Prompt field
- [ ] Settings shows Model Management with 3 models (all "not downloaded")
- [ ] Back from Settings returns to Conversation List
- [ ] FAB navigates to Chat screen
- [ ] Chat screen shows model selector dropdown in toolbar
- [ ] Chat screen shows message input at bottom
- [ ] Typing a message and sending creates a conversation (after model is loaded)
- [ ] Back from Chat returns to Conversation List showing the new conversation
- [ ] Swiping a conversation deletes it

**Step 5: Commit**

```bash
git add -A
git commit -m "chore: final integration verification"
```

---

## Summary

| Task | Description | Files Created/Modified |
|------|-------------|----------------------|
| 1 | Dependencies & Build Config | 4 modified |
| 2 | Hilt App + DI Shell | 3 created |
| 3 | Data Models + Tests | 5 created |
| 4 | Room DB + DAOs | 4 created, 1 modified |
| 5 | ChatRepository | 1 created |
| 6 | InferenceEngine | 1 created |
| 7 | ModelManager | 1 created |
| 8 | Download Worker | 1 created, 2 modified |
| 9 | PreferencesManager | 1 created |
| 10 | Navigation Setup | 1 created, 1 modified |
| 11 | ChatViewModel | 1 created, 1 modified |
| 12 | Chat UI Components | 4 created |
| 13 | Conversation List | 2 created |
| 14 | Settings Screen | 2 created, 1 modified |
| 15 | Wire Navigation | 1 modified |
| 16 | Lifecycle Handling | 1 modified |
| 17 | Final Integration | verification only |

**Total: ~28 new files, ~7 modified files, 17 tasks**
