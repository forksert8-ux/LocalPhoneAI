package local.phoneai

import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.RecyclerView

class MessageAdapter(
    private val items: MutableList<ChatMessage>
) : RecyclerView.Adapter<MessageAdapter.Holder>() {

    inner class Holder(view: View) : RecyclerView.ViewHolder(view) {
        val frame: FrameLayout = view as FrameLayout
        val text: TextView = view.findViewById(R.id.messageText)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): Holder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_message, parent, false)
        return Holder(view)
    }

    override fun onBindViewHolder(holder: Holder, position: Int) {
        val item = items[position]

        holder.text.text = item.text
        holder.text.setBackgroundResource(
            if (item.isUser) R.drawable.bubble_user else R.drawable.bubble_bot
        )

        holder.text.setTextColor(
            ContextCompat.getColor(
                holder.text.context,
                if (item.isUser) android.R.color.white else android.R.color.black
            )
        )

        val lp = holder.text.layoutParams as FrameLayout.LayoutParams
        lp.gravity = if (item.isUser) Gravity.END else Gravity.START
        holder.text.layoutParams = lp
    }

    override fun getItemCount(): Int = items.size

    fun addMessage(message: ChatMessage) {
        items.add(message)
        notifyItemInserted(items.size - 1)
    }
}
