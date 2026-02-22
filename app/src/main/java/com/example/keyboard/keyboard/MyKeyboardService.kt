package com.example.keyboard.keyboard

import android.content.ClipDescription
import android.content.Intent
import android.os.Handler
import android.view.KeyEvent
import android.view.View
import android.view.inputmethod.InputConnection
import android.view.inputmethod.InputMethodManager
import androidx.core.content.FileProvider
import androidx.core.view.inputmethod.InputConnectionCompat
import androidx.core.view.inputmethod.InputContentInfoCompat
import androidx.recyclerview.widget.RecyclerView
import com.example.keyboard.R
import com.google.android.flexbox.*
import android.inputmethodservice.InputMethodService
import android.view.inputmethod.EditorInfo
import android.widget.Button
import androidx.core.view.inputmethod.EditorInfoCompat
import com.example.keyboard.MainActivity
import com.google.android.material.chip.Chip
import com.google.android.material.chip.ChipGroup
import java.io.File

class MyKeyboardService : InputMethodService() {

    private lateinit var typeChipGroup: ChipGroup
    private lateinit var categoryChipGroup: ChipGroup
    private lateinit var recyclerView: RecyclerView
    private lateinit var adapter: KeyboardAdapter
    private var isSendingGif = false

    private var currentType: ItemType = ItemType.EMOJI
    private var currentCategory: String = ""

    override fun onCreateInputView(): View {
        // 使用 ContextThemeWrapper 套用 MaterialComponents Theme
        val themedContext = android.view.ContextThemeWrapper(this, R.style.Theme_MyKeyboard)
        val inflater = layoutInflater.cloneInContext(themedContext)
        val view = inflater.inflate(R.layout.keyboard_layout, null)

        // 原本的初始化程式碼
        typeChipGroup = view.findViewById(R.id.typeChipGroup)
        categoryChipGroup = view.findViewById(R.id.categoryChipGroup)
        recyclerView = view.findViewById(R.id.contentRecyclerView)

        // RecyclerView 設定 Flexbox
        recyclerView.layoutManager = FlexboxLayoutManager(this).apply {
            flexDirection = FlexDirection.ROW
            flexWrap = FlexWrap.WRAP
            justifyContent = JustifyContent.FLEX_START
            alignItems = AlignItems.FLEX_START
        }

        adapter = KeyboardAdapter()
        recyclerView.adapter = adapter
        adapter.onItemClick = { item ->
            if (item.type == ItemType.EMOJI) {
                currentInputConnection?.commitText(item.content, 1)
            } else if (item.type == ItemType.GIF) {
                sendGif(currentInputConnection, item.content)
            }
        }

        setupTypeChips()
        setupCategoryChips()
        updateRecycler()
        setupKeyboardButtons(view)

        return view
    }

    private fun setupKeyboardButtons(view: View) {
        val deleteKey = view.findViewById<Button>(R.id.deleteButton)
        val enterKey = view.findViewById<Button>(R.id.enterButton)
        val switchKey = view.findViewById<Button>(R.id.switchKeyboardButton)
        val spaceKey = view.findViewById<Button>(R.id.spaceButton)

        val repeatHandler = Handler()
        var isSpacePressed = false
        var isDeletePressed = false

        val spaceRunnable = object : Runnable {
            override fun run() {
                if (isSpacePressed) {
                    currentInputConnection?.commitText(" ", 1)
                    repeatHandler.postDelayed(this, 100)
                }
            }
        }
        val deleteRunnable = object : Runnable {
            override fun run() {
                if (isDeletePressed) {
                    currentInputConnection?.deleteSurroundingText(1, 0)
                    repeatHandler.postDelayed(this, 100)
                }
            }
        }

        spaceKey.setOnTouchListener { _, event ->
            when (event.action) {
                android.view.MotionEvent.ACTION_DOWN -> {
                    isSpacePressed = true
                    currentInputConnection?.commitText(" ", 1)
                    repeatHandler.postDelayed(spaceRunnable, 300)
                }
                android.view.MotionEvent.ACTION_UP,
                android.view.MotionEvent.ACTION_CANCEL -> {
                    isSpacePressed = false
                    repeatHandler.removeCallbacks(spaceRunnable)
                }
            }
            true
        }

        deleteKey.setOnTouchListener { _, event ->
            when (event.action) {
                android.view.MotionEvent.ACTION_DOWN -> {
                    isDeletePressed = true
                    currentInputConnection?.deleteSurroundingText(1, 0)
                    repeatHandler.postDelayed(deleteRunnable, 300)
                }
                android.view.MotionEvent.ACTION_UP,
                android.view.MotionEvent.ACTION_CANCEL -> {
                    isDeletePressed = false
                    repeatHandler.removeCallbacks(deleteRunnable)
                }
            }
            true
        }

        enterKey.setOnClickListener {
            currentInputConnection?.sendKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_ENTER))
        }

        switchKey.setOnClickListener {
            switchKeyboard()
        }
    }

    private fun setupTypeChips() {
        typeChipGroup.removeAllViews()
        val themedContext = android.view.ContextThemeWrapper(this, R.style.Theme_MyKeyboard)

        listOf("Emoji", "GIF").forEachIndexed { index, text ->
            val chip = Chip(themedContext).apply {
                this.text = text
                isCheckable = true
                // 初始化選中：如果 currentType 對應的 chip 就選中
                isChecked = if (currentType == ItemType.EMOJI) index == 0 else index == 1

                setOnClickListener {
                    // 更新 currentType
                    currentType = if (index == 0) ItemType.EMOJI else ItemType.GIF
                    // 切換 Type 時，重置分類為 null 或全部
                    currentCategory = ""
                    setupCategoryChips()
                    updateRecycler()

                    // 確保只有這個 chip 被選中
                    for (i in 0 until typeChipGroup.childCount) {
                        val c = typeChipGroup.getChildAt(i) as Chip
                        c.isChecked = i == index
                    }
                }
            }
            typeChipGroup.addView(chip)
        }
    }

    private fun setupCategoryChips() {
        categoryChipGroup.removeAllViews()
        val themedContext = android.view.ContextThemeWrapper(this, R.style.Theme_MyKeyboard)
        val categories = KeyboardRepository.getCategories(currentType)

        categories.forEach { category ->
            val chip = Chip(themedContext).apply {
                text = category
                isCheckable = true
                isChecked = category == currentCategory
                setOnClickListener {
                    currentCategory = if (currentCategory == category) "" else category
                    updateRecycler()
                    highlightSelectedCategory(currentCategory)
                }
            }
            categoryChipGroup.addView(chip)
        }
    }


    private fun highlightSelectedCategory(selected: String) {
        for (i in 0 until categoryChipGroup.childCount) {
            val chip = categoryChipGroup.getChildAt(i) as Chip
            chip.isChecked = chip.text == selected
        }
    }

    private fun updateRecycler() {
        val items = if (currentCategory.isEmpty()) {
            // category 空時，把所有分類都拿來合併
            KeyboardRepository.getCategories(currentType)
                .flatMap { category -> KeyboardRepository.getItems(currentType, category) }
        } else {
            KeyboardRepository.getItems(currentType, currentCategory)
        }
        adapter.submitList(items.distinctBy { it.content })
    }


    private fun sendGif(ic: InputConnection?, gifPath: String) {
        if (ic == null || isSendingGif) return
        isSendingGif = true

        val gifFile = File(gifPath)

        if (isInstagram()) {
            val intent = Intent(this, MainActivity::class.java).apply {
                putExtra("GIF_PATH", gifFile.absolutePath)
                putExtra("TARGET", "INSTAGRAM")
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            startActivity(intent)
            Handler(mainLooper).postDelayed({ isSendingGif = false }, 500)
            return
        }

        val uri = FileProvider.getUriForFile(this, "$packageName.fileprovider", gifFile)
        val description = ClipDescription("GIF", arrayOf("image/gif"))
        val contentInfo = InputContentInfoCompat(uri, description, null)

        InputConnectionCompat.commitContent(
            ic,
            currentInputEditorInfo,
            contentInfo,
            InputConnectionCompat.INPUT_CONTENT_GRANT_READ_URI_PERMISSION,
            null
        )

        Handler(mainLooper).postDelayed({ isSendingGif = false }, 500)
    }

    override fun onStartInput(editorInfo: EditorInfo?, restarting: Boolean) {
        super.onStartInput(editorInfo, restarting)
        editorInfo?.let {
            EditorInfoCompat.setContentMimeTypes(it, arrayOf("image/gif"))
        }
    }

    fun switchKeyboard() {
        val imm = getSystemService(INPUT_METHOD_SERVICE) as InputMethodManager
        imm.showInputMethodPicker()
    }

    private fun isInstagram(): Boolean {
        return currentInputEditorInfo?.packageName == "com.instagram.android"
    }
}
