package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ads.RewardedAdManager
import com.example.data.ai.PlaceholderAiRepository
import com.example.data.local.BoardRepository
import com.example.data.local.SmartBoardDatabase
import com.example.data.network.ImageSearchRepository
import com.example.ui.theme.MyApplicationTheme
import com.example.ui.whiteboard.SmartBoardApp
import com.example.ui.whiteboard.WhiteboardViewModel

class MainActivity : ComponentActivity() {

    private lateinit var rewardedAdManager: RewardedAdManager

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        rewardedAdManager = RewardedAdManager(applicationContext).apply {
            initializeAndPreload()
        }

        val database = SmartBoardDatabase.getInstance(applicationContext)
        val boardRepository = BoardRepository(database.smartBoardDao())
        val aiRepository = PlaceholderAiRepository()
        val imageSearchRepository = ImageSearchRepository()

        setContent {
            MyApplicationTheme(darkTheme = false) {
                val vm: WhiteboardViewModel = viewModel(
                    factory = WhiteboardViewModel.Factory(
                        boardRepository = boardRepository,
                        aiRepository = aiRepository,
                        imageSearchRepository = imageSearchRepository
                    )
                )
                SmartBoardApp(
                    viewModel = vm,
                    rewardedAdManager = rewardedAdManager
                )
            }
        }
    }
}
