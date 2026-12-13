package com.secure.sinhalakeyboard.emoji

import android.content.Context
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.PopupWindow
import android.widget.TextView
import androidx.emoji2.widget.EmojiTextView
import androidx.recyclerview.widget.RecyclerView
import com.secure.sinhalakeyboard.KeyboardPreferences
import com.secure.sinhalakeyboard.R

class EmojiAdapter(
    private val context: Context,
    private val prefs: KeyboardPreferences,
    private val onEmojiClick: (String) -> Unit
) : RecyclerView.Adapter<EmojiAdapter.EmojiViewHolder>() {

    private var emojiList: List<Any> = emptyList() // String (for recents/search) or EmojiItem (for categories)

    fun submitList(list: List<Any>) {
        emojiList = list
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): EmojiViewHolder {
        val displayMetrics = context.resources.displayMetrics
        val cellSize = displayMetrics.widthPixels / 9

        val tv = EmojiTextView(context).apply {
            textSize = 20f
            gravity = Gravity.CENTER
            layoutParams = ViewGroup.LayoutParams(cellSize, cellSize)
            // Add state list background for feedback
            setBackgroundResource(R.drawable.key_normal_bg)
        }
        return EmojiViewHolder(tv)
    }

    override fun onBindViewHolder(holder: EmojiViewHolder, position: Int) {
        val item = emojiList[position]
        if (item is String) {
            holder.bind(item, false)
        } else if (item is EmojiItem) {
            holder.bind(item.emoji, item.supportsSkinTone)
        }
    }

    override fun getItemCount(): Int = emojiList.size

    inner class EmojiViewHolder(private val tv: TextView) : RecyclerView.ViewHolder(tv) {
        fun bind(emojiText: String, supportsSkinTone: Boolean) {
            tv.text = emojiText

            // On click
            tv.setOnClickListener {
                onEmojiClick(emojiText)
                prefs.addRecentEmoji(emojiText)
            }

            // On long click (skin tones)
            if (supportsSkinTone) {
                tv.setOnLongClickListener {
                    showSkinTonePopup(tv, emojiText)
                    true
                }
            } else {
                tv.setOnLongClickListener(null)
            }
        }
    }

    private fun showSkinTonePopup(anchorView: View, baseEmoji: String) {
        val popupView = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            setBackgroundResource(R.drawable.popup_bubble_bg)
            setPadding(12, 8, 12, 8)
        }

        val popupWindow = PopupWindow(
            popupView,
            LinearLayout.LayoutParams.WRAP_CONTENT,
            LinearLayout.LayoutParams.WRAP_CONTENT,
            true
        )

        val variations = listOf(baseEmoji) + (0 until 5).map { EmojiData.applySkinTone(baseEmoji, it) }

        for (v in variations) {
            val toneTv = EmojiTextView(context).apply {
                text = v
                textSize = 24f
                setPadding(14, 4, 14, 4)
                setOnClickListener {
                    onEmojiClick(v)
                    prefs.addRecentEmoji(v)
                    popupWindow.dismiss()
                }
            }
            popupView.addView(toneTv)
        }

        popupWindow.elevation = 20f
        popupWindow.showAsDropDown(anchorView, 0, -anchorView.height * 2)
    }
}
