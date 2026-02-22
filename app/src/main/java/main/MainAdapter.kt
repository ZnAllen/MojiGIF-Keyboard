package com.example.keyboard.main

import android.content.Context
import android.graphics.drawable.Drawable
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.bumptech.glide.load.resource.gif.GifDrawable
import com.example.keyboard.R
import com.example.keyboard.keyboard.ItemType
import com.example.keyboard.keyboard.KeyboardItem
import com.google.android.flexbox.FlexboxLayoutManager

class MainAdapter(
    private val context: Context,
    private val items: List<ItemWithHeader>,
    private val onGifClick: ((KeyboardItem) -> Unit)? = null,
    private val onDeleteClick: ((KeyboardItem) -> Unit)? = null // 新增刪除 callback
) : RecyclerView.Adapter<RecyclerView.ViewHolder>() {
    var isEditMode = false
    companion object {
        private const val TYPE_HEADER = 0
        private const val TYPE_ITEM = 1
    }

    data class ItemWithHeader(
        val item: KeyboardItem? = null,
        val header: String? = null
    )

    override fun getItemViewType(position: Int): Int {
        return if (items[position].header != null) TYPE_HEADER else TYPE_ITEM
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder {
        return if (viewType == TYPE_HEADER) {
            val view = LayoutInflater.from(parent.context)
                .inflate(R.layout.item_category_header, parent, false)
            HeaderViewHolder(view)
        } else {
            val view = LayoutInflater.from(parent.context)
                .inflate(R.layout.item_keyboard_item, parent, false)
            ItemViewHolder(view)
        }
    }

    override fun getItemCount(): Int = items.size

    override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
        val itemWithHeader = items[position]

        if (holder is HeaderViewHolder) {
            holder.headerText.text = itemWithHeader.header
        } else if (holder is ItemViewHolder) {
            val keyboardItem = itemWithHeader.item!!

            val imageView = holder.itemView.findViewById<ImageView>(R.id.itemImage)
            val textView = holder.itemView.findViewById<TextView>(R.id.itemText)
            val deleteButton = holder.itemView.findViewById<ImageView>(R.id.deleteButton)

            if (keyboardItem.type == ItemType.EMOJI) {
                imageView.visibility = View.GONE
                textView.visibility = View.VISIBLE
                textView.text = keyboardItem.content
            } else { // GIF
                textView.visibility = View.GONE
                imageView.visibility = View.VISIBLE

                // 固定高度，例如 120dp
                val targetHeight = context.resources.getDimensionPixelSize(R.dimen.gif_item_height)

                // Glide 載入 GifDrawable
                Glide.with(context)
                    .asGif()
                    .load(keyboardItem.content)
                    .into(object : com.bumptech.glide.request.target.CustomTarget<GifDrawable>() {
                        override fun onResourceReady(
                            resource: GifDrawable,
                            transition: com.bumptech.glide.request.transition.Transition<in GifDrawable>?
                        ) {
                            val intrinsicWidth = resource.intrinsicWidth
                            val intrinsicHeight = resource.intrinsicHeight

                            val calculatedWidth = (intrinsicWidth.toFloat() / intrinsicHeight * targetHeight).toInt()

                            // 更新 ImageView LayoutParams
                            val lp = imageView.layoutParams
                            lp.width = calculatedWidth
                            lp.height = targetHeight
                            imageView.layoutParams = lp

                            // 設定 GifDrawable 並啟動動畫
                            imageView.setImageDrawable(resource)
                            resource.start()
                        }

                        override fun onLoadCleared(placeholder: Drawable?) {}
                    })
            }

            // 點擊事件
            holder.itemView.setOnClickListener {
                if (keyboardItem.type == ItemType.GIF) {
                    onGifClick?.invoke(keyboardItem)
                }
            }

            // 刪除按鈕
            deleteButton?.apply {
                visibility = if (isEditMode) View.VISIBLE else View.GONE
                setOnClickListener { onDeleteClick?.invoke(keyboardItem) }
            }
        }
    }



    class HeaderViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val headerText: TextView = view.findViewById(R.id.headerText)
    }

    class ItemViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val textView: TextView = view.findViewById(R.id.itemText)
        val imageView: ImageView = view.findViewById(R.id.itemImage)
        val deleteButton: ImageView? = view.findViewById(R.id.deleteButton)
    }
    fun getItem(position: Int): ItemWithHeader? {
        return items.getOrNull(position)
    }

    // 取得 header 的位置
    fun getHeaderPosition(header: String): Int {
        return items.indexOfFirst { it.header == header }
    }
}

