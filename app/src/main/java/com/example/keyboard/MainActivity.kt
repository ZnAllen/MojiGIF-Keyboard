package com.example.keyboard

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.widget.*
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.keyboard.keyboard.ItemType
import com.example.keyboard.keyboard.KeyboardRepository
import com.example.keyboard.main.MainAdapter
import com.google.android.material.tabs.TabLayout
import com.google.android.flexbox.FlexboxLayout
import com.google.android.material.chip.Chip
import java.io.File
import com.arthenica.ffmpegkit.FFmpegKit
import com.arthenica.ffmpegkit.ReturnCode
import androidx.core.content.FileProvider
import com.example.keyboard.keyboard.KeyboardItem
import com.google.android.flexbox.AlignItems
import com.google.android.flexbox.FlexDirection
import com.google.android.flexbox.FlexWrap
import com.google.android.flexbox.FlexboxLayoutManager


class MainActivity : AppCompatActivity() {

    private val PICK_GIF = 1001
    private lateinit var recyclerView: RecyclerView
    private lateinit var adapter: MainAdapter

    private var currentType = ItemType.GIF
    private var isEditMode = false
    private var selectedCategory: String = "全部"

    private lateinit var categoryFlex: FlexboxLayout

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_main)

        // Buttons
        val editButton = findViewById<Button>(R.id.editButton)
        val addButton = findViewById<Button>(R.id.addEmojiButton)

        // FlexboxLayout for categories
        categoryFlex = findViewById(R.id.categoryFlex)

        addButton.setOnClickListener { showAddItemChooser() }

        // RecyclerView setup
        recyclerView = findViewById(R.id.mainRecyclerView)

        val layoutManager = FlexboxLayoutManager(this).apply {
            flexDirection = FlexDirection.ROW   // 水平排列
            flexWrap = FlexWrap.WRAP            // 自動換行
            alignItems = AlignItems.FLEX_START
        }
        recyclerView.layoutManager = layoutManager

        refreshList()

        // Edge-to-edge padding
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(bars.left, bars.top, bars.right, bars.bottom)
            insets
        }

        // TabLayout
        val tabLayout = findViewById<TabLayout>(R.id.typeTab)
        tabLayout.addTab(tabLayout.newTab().setText("GIF"))
        tabLayout.addTab(tabLayout.newTab().setText("表情符號"))

        tabLayout.addOnTabSelectedListener(object : TabLayout.OnTabSelectedListener {
            override fun onTabSelected(tab: TabLayout.Tab?) {
                currentType = if (tab?.position == 0) ItemType.GIF else ItemType.EMOJI
                refreshList()
            }
            override fun onTabUnselected(tab: TabLayout.Tab?) {}
            override fun onTabReselected(tab: TabLayout.Tab?) {}
        })

        editButton.setOnClickListener {
            isEditMode = !isEditMode
            adapter.isEditMode = isEditMode
            adapter.notifyDataSetChanged()
        }
        handleIncomingIntent(intent)
    }

    private fun refreshList() {
        setupCategoryChips()

        val categories = KeyboardRepository.getCategories(currentType).toMutableList()
        if (!categories.contains("全部")) categories.add(0, "全部")

        val displayList = mutableListOf<MainAdapter.ItemWithHeader>()

        val sortedCategories = if (selectedCategory == "全部") {
            categories.filter { it != "全部" }
        } else {
            listOf(selectedCategory) + categories.filter { it != "全部" && it != selectedCategory }
        }

        sortedCategories.forEach { category ->
            val items = KeyboardRepository.getItems(currentType, category)
            if (items.isNotEmpty()) {
                displayList.add(MainAdapter.ItemWithHeader(header = category))
                items.forEach { displayList.add(MainAdapter.ItemWithHeader(item = it)) }
            }
        }

        adapter = MainAdapter(
            context = this,
            items = displayList,
            onGifClick = { gifItem -> shareGifToInstagram(gifItem.content) },
            onDeleteClick = { item -> deleteItem(item) }
        )
        adapter.isEditMode = isEditMode
        recyclerView.adapter = adapter
    }

    private fun deleteItem(item: KeyboardItem) {
        AlertDialog.Builder(this)
            .setTitle("刪除確認")
            .setMessage("確定要刪除這個素材嗎？")
            .setPositiveButton("刪除") { _, _ ->
                KeyboardRepository.deleteItem(item)
                if (item.type == ItemType.GIF) {
                    val file = File(item.content)
                    if (file.exists()) file.delete()
                }
                Toast.makeText(this, "已刪除", Toast.LENGTH_SHORT).show()
                refreshList()
            }
            .setNegativeButton("取消", null)
            .show()
    }

    /* 新增入口 */
    private fun showAddItemChooser() {
        val items = arrayOf("新增顏文字", "新增 GIF")
        AlertDialog.Builder(this)
            .setTitle("新增素材")
            .setItems(items) { _, which ->
                when (which) {
                    0 -> showAddEmojiDialog()
                    1 -> pickGif()
                }
            }
            .show()
    }

    private fun showAddEmojiDialog() {
        val view = layoutInflater.inflate(R.layout.dialog_add_emoji, null)
        val emojiEdit = view.findViewById<EditText>(R.id.newEmojiEditText)
        val spinner = view.findViewById<Spinner>(R.id.categorySpinner)
        val newCategoryEdit = view.findViewById<EditText>(R.id.newCategoryEditText)

        val categories = KeyboardRepository.getCategories(ItemType.EMOJI)
        spinner.adapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, categories)

        AlertDialog.Builder(this)
            .setTitle("新增顏文字")
            .setView(view)
            .setPositiveButton("新增") { _, _ ->
                val emoji = emojiEdit.text.toString()
                val category = newCategoryEdit.text.toString()
                    .ifBlank { spinner.selectedItem as? String ?: "未分類" }

                if (emoji.isNotBlank()) {
                    KeyboardRepository.addEmoji(emoji, category)
                    Toast.makeText(this, "已新增顏文字", Toast.LENGTH_SHORT).show()
                    refreshList()
                }
            }
            .setNegativeButton("取消", null)
            .show()
    }

    private fun pickGif() {
        val intent = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
            addCategory(Intent.CATEGORY_OPENABLE)
            type = "image/gif"
        }
        startActivityForResult(intent, PICK_GIF)
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == PICK_GIF && resultCode == Activity.RESULT_OK) {
            val uri = data?.data ?: return
            showAddGifDialog(uri)
        }
    }

    private fun showAddGifDialog(uri: Uri) {
        val view = layoutInflater.inflate(R.layout.dialog_add_gif, null)
        val spinner = view.findViewById<Spinner>(R.id.categorySpinner)
        val newCategoryEdit = view.findViewById<EditText>(R.id.newCategoryEditText)

        val categories = KeyboardRepository.getCategories(ItemType.GIF)
        spinner.adapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, categories)

        AlertDialog.Builder(this)
            .setTitle("新增 GIF")
            .setView(view)
            .setPositiveButton("新增") { _, _ ->
                val category = newCategoryEdit.text.toString()
                    .ifBlank { spinner.selectedItem as? String ?: "未分類" }

                val path = copyGifToInternal(uri)
                KeyboardRepository.addGif(path, category)
                Toast.makeText(this, "GIF 已新增", Toast.LENGTH_SHORT).show()
                refreshList()
            }
            .setNegativeButton("取消", null)
            .show()
    }

    private fun copyGifToInternal(uri: Uri): String {
        val dir = File(filesDir, "gifs")
        if (!dir.exists()) dir.mkdirs()

        val file = File(dir, "gif_${System.currentTimeMillis()}.gif")
        contentResolver.openInputStream(uri)?.use { input ->
            file.outputStream().use { output -> input.copyTo(output) }
        }
        return file.absolutePath
    }

    private fun shareGifToInstagram(gifPath: String) {
        val gifFile = File(gifPath)
        if (!gifFile.exists()) {
            Toast.makeText(this, "檔案不存在", Toast.LENGTH_SHORT).show()
            return
        }
        convertGifToMp4(gifFile) { mp4File -> mp4File?.let { shareMp4ToInstagram(it) } }
    }

    private fun convertGifToMp4(gifFile: File, callback: (mp4File: File?) -> Unit) {
        val mp4File = File(cacheDir, "temp.mp4")
        val cmd = "-y -i ${gifFile.absolutePath} -movflags faststart -pix_fmt yuv420p -vf scale=trunc(iw/2)*2:trunc(ih/2)*2 ${mp4File.absolutePath}"

        FFmpegKit.executeAsync(cmd) { session ->
            if (ReturnCode.isSuccess(session.returnCode)) callback(mp4File) else callback(null)
        }
    }

    private fun shareMp4ToInstagram(mp4File: File) {
        val uri = FileProvider.getUriForFile(this, "$packageName.fileprovider", mp4File)
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "video/mp4"
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        if (shareIntent.resolveActivity(packageManager) != null)
            startActivity(Intent.createChooser(shareIntent, "分享到 Instagram"))
        else
            Toast.makeText(this, "沒有可以分享的 App", Toast.LENGTH_SHORT).show()
    }

    /* ===================== FlexboxLayout Chip Setup ===================== */
    private fun setupCategoryChips() {
        categoryFlex.removeAllViews()

        val categories = KeyboardRepository.getCategories(currentType).toMutableList()
        if (!categories.contains("全部")) categories.add(0, "全部")

        categories.forEach { category ->
            val chip = Chip(this).apply {
                text = category
                isCheckable = true
                isChecked = selectedCategory == category
            }

            val lp = FlexboxLayout.LayoutParams(
                FlexboxLayout.LayoutParams.WRAP_CONTENT,
                FlexboxLayout.LayoutParams.WRAP_CONTENT
            ).apply { setMargins(8, 8, 8, 8) }

            chip.layoutParams = lp

            chip.setOnClickListener {
                selectedCategory = category
                refreshList()

                // 取消其他 Chip 選中
                for (i in 0 until categoryFlex.childCount) {
                    val other = categoryFlex.getChildAt(i) as Chip
                    if (other != chip) other.isChecked = false
                }

                // 滾動到 header
                val pos = adapter.getHeaderPosition(category)
                if (pos >= 0) recyclerView.scrollToPosition(pos)
            }

            categoryFlex.addView(chip)
        }
    }
    private fun handleIncomingIntent(intent: Intent?) {
        intent ?: return

        val target = intent.getStringExtra("TARGET")
        val gifPath = intent.getStringExtra("GIF_PATH")

        if (target == "INSTAGRAM" && gifPath != null) {
            shareGifToInstagram(gifPath)
        }
    }
}
