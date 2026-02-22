package com.example.keyboard.keyboard

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.example.keyboard.R
class KeyboardAdapter : RecyclerView.Adapter<KeyboardAdapter.ViewHolder>() {
    private val items = mutableListOf<KeyboardItem>()

    // 點擊事件 callback
    var onItemClick: ((KeyboardItem) -> Unit)? = null
    var onDeleteClick: ((KeyboardItem) -> Unit)? = null  // 新增刪除 callback

    fun submitList(newList: List<KeyboardItem>) {
        items.clear()
        items.addAll(newList)
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_keyboard, parent, false)
        return ViewHolder(view)
    }

    override fun getItemCount(): Int = items.size

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        holder.bind(items[position])
    }

    inner class ViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        private val textView: TextView = view.findViewById(R.id.itemText)
        private val imageView: ImageView = view.findViewById(R.id.itemImage)
        private val deleteButton: ImageView? = view.findViewById(R.id.deleteButton) // 需在 layout 加一個 ImageView 作為刪除按鈕

        fun bind(item: KeyboardItem) {
            if (item.type == ItemType.EMOJI) {
                textView.visibility = View.VISIBLE
                imageView.visibility = View.GONE
                textView.text = item.content
            } else {
                textView.visibility = View.GONE
                imageView.visibility = View.VISIBLE
                Glide.with(imageView.context).asGif().load(item.content).into(imageView)
            }

            itemView.setOnClickListener { onItemClick?.invoke(item) }

            // 只對 GIF 顯示刪除按鈕
            if (item.type == ItemType.GIF) {
                deleteButton?.visibility = View.VISIBLE
                deleteButton?.setOnClickListener {
                    onDeleteClick?.invoke(item)
                }
            } else {
                deleteButton?.visibility = View.GONE
            }

            // 可選：長按也能刪除
            itemView.setOnLongClickListener {
                if (item.type == ItemType.GIF) {
                    onDeleteClick?.invoke(item)
                    true
                } else false
            }
        }
    }
}
