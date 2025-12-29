package com.example.mapbox

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.mapbox.search.result.SearchSuggestion

class SearchAdapter(
    private val onItemClick: (SearchSuggestion) -> Unit
) : RecyclerView.Adapter<SearchAdapter.SearchViewHolder>() {

    private var suggestions: List<SearchSuggestion> = emptyList()

    fun updateSuggestions(newSuggestions: List<SearchSuggestion>) {
        suggestions = newSuggestions
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): SearchViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_search_result, parent, false)
        return SearchViewHolder(view)
    }

    override fun onBindViewHolder(holder: SearchViewHolder, position: Int) {
        holder.bind(suggestions[position])
    }

    override fun getItemCount(): Int = suggestions.size

    inner class SearchViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val nameTextView: TextView = itemView.findViewById(R.id.searchResultName)
        private val addressTextView: TextView = itemView.findViewById(R.id.searchResultAddress)

        fun bind(suggestion: SearchSuggestion) {
            nameTextView.text = suggestion.name

            // Build address from available info
            val addressParts = mutableListOf<String>()

            suggestion.address?.let { address ->
                address.place?.let { addressParts.add(it) }
                address.region?.let { addressParts.add(it) }
            }

            val descriptionText = when {
                addressParts.isNotEmpty() -> addressParts.joinToString(", ")
                suggestion.descriptionText != null -> suggestion.descriptionText
                else -> ""
            }

            addressTextView.text = descriptionText
            addressTextView.visibility = if (descriptionText.isNullOrEmpty()) View.GONE else View.VISIBLE

            itemView.setOnClickListener {
                onItemClick(suggestion)
            }
        }
    }
}