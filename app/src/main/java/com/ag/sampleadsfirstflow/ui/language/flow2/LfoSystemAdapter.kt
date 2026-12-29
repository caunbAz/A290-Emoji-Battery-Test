package com.ag.sampleadsfirstflow.ui.language.flow2

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.view.isVisible
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.ag.sampleadsfirstflow.R
import com.ag.sampleadsfirstflow.databinding.ItemLanguageHeaderBinding
import com.ag.sampleadsfirstflow.databinding.ItemLfoLanguageBinding
import com.ag.sampleadsfirstflow.ui.language.HeaderItem
import com.ag.sampleadsfirstflow.ui.language.ILangInterface
import com.ag.sampleadsfirstflow.ui.language.LanguageItem
import com.ag.sampleadsfirstflow.utils.extensions.locked
import com.ag.sampleadsfirstflow.utils.extensions.unlock

class LfoSystemAdapter :
    ListAdapter<ILangInterface, LfoSystemAdapter.BaseLanguageViewHolder>(LanguageItemDiffCallback()) {
    private var onItemSelected: ((LanguageItem) -> Unit)? = null
    private var tutorialMode: Boolean = false

    fun setOnItemSelected(listener: (LanguageItem) -> Unit) {
        onItemSelected = listener
    }

    override fun getItemViewType(position: Int): Int {
        return if (getItem(position) is HeaderItem) ITEM_VIEW_HEADER else ITEM_VIEW_LANG
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): BaseLanguageViewHolder {
        return if (viewType == ITEM_VIEW_LANG) {
            val binding = ItemLfoLanguageBinding.inflate(
                LayoutInflater.from(parent.context),
                parent,
                false
            )
            LanguageViewHolder(binding).apply {
                itemView.setOnClickListener {
                    if (!isEnable) return@setOnClickListener
                    val position = adapterPosition
                    if (position != RecyclerView.NO_POSITION) {
                        (getItem(position) as? LanguageItem)?.let { item ->
                            onItemSelected?.invoke(item)
                        }
                    }
                }
            }
        } else {
            LanguageHeaderViewHolder(
                ItemLanguageHeaderBinding.inflate(
                    LayoutInflater.from(parent.context),
                    parent,
                    false
                )
            )
        }
    }

    override fun onBindViewHolder(holder: BaseLanguageViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    override fun onBindViewHolder(
        holder: BaseLanguageViewHolder,
        position: Int,
        payloads: MutableList<Any>
    ) {
        if (payloads.isNotEmpty() && payloads[0] == PAYLOAD_SELECTION_CHANGE) {
            val item = getItem(position) as? LanguageItem ?: return
            holder.updateSelectionState(item.isChoose)
        } else {
            super.onBindViewHolder(holder, position, payloads)
        }
    }

    /**
     * Mutates the shared [LanguageItem] instances in place (rather than submitting copies) so the
     * pick survives into the next screen, which is a separate Activity backed by the same list.
     */
    fun selectItem(item: LanguageItem) {
        val indexUnselected = currentList.indexOfFirst { it is LanguageItem && it.isChoose }
        val indexSelected = currentList.indexOfFirst { it === item }
        item.isChoose = true
        item.isDefault = false
        if (indexUnselected != -1 && indexUnselected != indexSelected) {
            (currentList[indexUnselected] as? LanguageItem)?.isChoose = false
            notifyItemChanged(indexUnselected, PAYLOAD_SELECTION_CHANGE)
        }
        if (indexSelected != -1) {
            notifyItemChanged(indexSelected, PAYLOAD_SELECTION_CHANGE)
        }
    }

    fun getSelectedLanguage(): LanguageItem? =
        currentList.filterIsInstance<LanguageItem>().firstOrNull { it.isChoose }

    fun enableTutorialMode() {
        tutorialMode = true
        val defaultPosition = currentList.indexOfFirst {
            it is LanguageItem && it.isDefault
        }
        if (defaultPosition != -1) {
            notifyItemChanged(defaultPosition)
        }
    }

    private var isEnable: Boolean = true

    abstract inner class BaseLanguageViewHolder(
        parent: View
    ) : RecyclerView.ViewHolder(parent) {
        abstract fun bind(item: ILangInterface)

        open fun updateSelectionState(isSelected: Boolean) = Unit
    }

    inner class LanguageViewHolder(
        private val binding: ItemLfoLanguageBinding
    ) : BaseLanguageViewHolder(binding.root) {

        override fun bind(item: ILangInterface) {
            if (item !is LanguageItem) return
            with(binding) {
                if (!isEnable) {
                    binding.imgItemFlag.locked()
                } else {
                    binding.imgItemFlag.unlock()
                }

                if (item.isSystemDefault) {
                    imgItemFlag.setImageResource(R.drawable.ic_system_default)
                    tvItemName.text = root.context.getString(R.string.system_default_language)
                } else {
                    imgItemFlag.setImageResource(item.flagId)
                    tvItemName.text = item.name
                }
                updateSelectionState(item.isChoose)
                lavClick.isVisible = tutorialMode && item.isDefault
            }
        }

        override fun updateSelectionState(isSelected: Boolean) {
            with(binding) {
                binding.imgItemSelect.apply {
                    this.isSelected = isSelected
                    if (isSelected) {
                        setImageResource(R.drawable.ic_language_selected)
                    } else {
                        setImageResource(R.drawable.ic_language_unselected)
                    }
                }
                binding.llItemLanguage.isSelected = isSelected

            }
        }
    }

    inner class LanguageHeaderViewHolder(
        private val binding: ItemLanguageHeaderBinding
    ) : BaseLanguageViewHolder(binding.root) {

        override fun bind(item: ILangInterface) {
            if (item !is HeaderItem) return
            binding.textHeader.text = binding.root.context.getString(item.stringId)
        }
    }


    private class LanguageItemDiffCallback : DiffUtil.ItemCallback<ILangInterface>() {
        override fun areItemsTheSame(oldItem: ILangInterface, newItem: ILangInterface): Boolean {
            return when (oldItem) {
                is LanguageItem if newItem is LanguageItem ->
                    oldItem.code == newItem.code && oldItem.isSystemDefault == newItem.isSystemDefault

                is HeaderItem if newItem is HeaderItem -> oldItem.stringId == newItem.stringId
                else -> false
            }
        }

        override fun areContentsTheSame(oldItem: ILangInterface, newItem: ILangInterface): Boolean {
            return when (oldItem) {
                is LanguageItem if newItem is LanguageItem -> oldItem == newItem
                is HeaderItem if newItem is HeaderItem -> oldItem == newItem
                else -> false
            }
        }

        override fun getChangePayload(oldItem: ILangInterface, newItem: ILangInterface): Any? {
            return if (
                oldItem is LanguageItem &&
                newItem is LanguageItem &&
                oldItem.isChoose != newItem.isChoose
            ) {
                PAYLOAD_SELECTION_CHANGE
            } else {
                null
            }
        }
    }
    fun setEnable(enable: Boolean) {
        this.isEnable = enable
        notifyDataSetChanged()
    }
    companion object {
        private const val PAYLOAD_SELECTION_CHANGE = "payload_selection_change"
        private const val ITEM_VIEW_LANG = 1
        private const val ITEM_VIEW_HEADER = 2
    }
}
