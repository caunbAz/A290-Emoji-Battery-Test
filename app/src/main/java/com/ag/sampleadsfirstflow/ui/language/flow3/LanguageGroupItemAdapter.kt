package com.ag.sampleadsfirstflow.ui.language.flow3

import android.util.TypedValue
import android.view.LayoutInflater
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.core.view.isVisible
import androidx.recyclerview.widget.RecyclerView
import com.ag.sampleadsfirstflow.R
import com.ag.sampleadsfirstflow.databinding.ItemLangV3GroupBinding
import com.ag.sampleadsfirstflow.databinding.ItemLangV3SingleBinding
import com.ag.sampleadsfirstflow.databinding.ItemLangV3SubBinding
import com.ag.sampleadsfirstflow.databinding.ItemLangV3SystemDefaultBinding
import com.ag.sampleadsfirstflow.ui.language.LanguageGroupItem
import com.ag.sampleadsfirstflow.utils.extensions.gone
import com.ag.sampleadsfirstflow.utils.extensions.locked
import com.ag.sampleadsfirstflow.utils.extensions.unlock
import com.ag.sampleadsfirstflow.utils.extensions.visible

class LanguageGroupItemAdapter : RecyclerView.Adapter<RecyclerView.ViewHolder>() {

    sealed class Item {
        data class Group(
            val parentName: String,
            val flagId: Int,
            val subItems: List<LanguageGroupItem>,
            var isExpanded: Boolean = false
        ) : Item()

        data class Single(val language: LanguageGroupItem) : Item()
        data object SystemDefault : Item()
    }

    private val items = mutableListOf<Item>()
    private var selectedLanguage: LanguageGroupItem? = null
    private var isSystemDefaultSelected = false
    private var onLanguageSelected: (LanguageGroupItem) -> Unit = {}
    private var isEnabled = true

    companion object {
        private const val VIEW_TYPE_GROUP = 0
        private const val VIEW_TYPE_SINGLE = 1
        private const val VIEW_TYPE_SYSTEM_DEFAULT = 2
        const val SYSTEM_DEFAULT_CODE = ""
    }

    fun setOnLanguageSelected(listener: (LanguageGroupItem) -> Unit) = apply {
        onLanguageSelected = listener
    }

    private var onSelectedHeader: (parentName: String) -> Unit = {}
    fun setSelectGroupHeader(onSelectedHeader: (parentName: String) -> Unit) = apply {
        this.onSelectedHeader = onSelectedHeader
    }

    fun setEnabled(enabled: Boolean) {
        isEnabled = enabled
        notifyDataSetChanged()
    }

    fun getSelectedLanguage(): LanguageGroupItem? = selectedLanguage

    fun selectLanguage(language: LanguageGroupItem) {
        selectedLanguage = language
        isSystemDefaultSelected = false
        notifyDataSetChanged()
    }

    fun autoSelectDefault() {
        selectedLanguage = null
        isSystemDefaultSelected = true
        notifyDataSetChanged()
    }

    fun buildFromGroupItems(
        languages: List<LanguageGroupItem>,
        selectedCode: String? = null,
        expandGroupName: String? = null,
        isApplySelected: Boolean = false,
        groupHeaderFlags: Map<String, Int> = emptyMap(),
        includeSystemDefault: Boolean = true
    ) {
        items.clear()
        val groupMap = linkedMapOf<String, MutableList<LanguageGroupItem>>()
        for (lang in languages) {
            if (lang.groupParentName.isNotEmpty()) {
                groupMap.getOrPut(lang.groupParentName) { mutableListOf() }.add(lang)
            }
        }
        val processed = mutableSetOf<String>()
        for (lang in languages) {
            if (lang.groupParentName.isEmpty()) continue
            if (lang.groupParentName in processed) continue
            processed.add(lang.groupParentName)
            val group = groupMap[lang.groupParentName] ?: continue
            val headerFlag = groupHeaderFlags[lang.groupParentName] ?: lang.flagId
            items.add(Item.Group(lang.groupParentName, headerFlag, group))
        }
        if (includeSystemDefault) {
            items.add(Item.SystemDefault)
        }
        for (lang in languages) {
            if (lang.groupParentName.isEmpty()) {
                items.add(Item.Single(lang))
            }
        }
        selectedLanguage = selectedCode?.let { code -> languages.find { it.code == code } }
        isSystemDefaultSelected = includeSystemDefault &&
                selectedLanguage == null &&
                (selectedCode == null || selectedCode == SYSTEM_DEFAULT_CODE)

        selectedLanguage?.let { selected ->
            items.filterIsInstance<Item.Group>().find { group ->
                group.subItems.any { it.code == selected.code }
            }?.isExpanded = true
        }
        if (expandGroupName != null) {
            items.filterIsInstance<Item.Group>()
                .find { it.parentName == expandGroupName }?.isExpanded = true
        }

        if (isApplySelected) {
            items.forEachIndexed { _, item ->
                if (item is Item.Single) {
                    item.language.isChoose = false
                } else if (item is Item.Group) {
                    item.isExpanded = false
                    item.subItems.forEach {
                        it.isChoose = false
                    }
                }
            }
        }
        notifyDataSetChanged()
    }

    override fun getItemCount() = items.size

    override fun getItemViewType(position: Int) = when (items[position]) {
        is Item.Group -> VIEW_TYPE_GROUP
        is Item.Single -> VIEW_TYPE_SINGLE
        is Item.SystemDefault -> VIEW_TYPE_SYSTEM_DEFAULT
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder {
        val inflater = LayoutInflater.from(parent.context)
        return when (viewType) {
            VIEW_TYPE_GROUP -> GroupViewHolder(
                ItemLangV3GroupBinding.inflate(
                    inflater,
                    parent,
                    false
                )
            )

            VIEW_TYPE_SYSTEM_DEFAULT -> SystemDefaultViewHolder(
                ItemLangV3SystemDefaultBinding.inflate(
                    inflater,
                    parent,
                    false
                )
            )

            else -> SingleViewHolder(ItemLangV3SingleBinding.inflate(inflater, parent, false))
        }
    }

    override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
        when (val item = items[position]) {
            is Item.Group -> (holder as GroupViewHolder).bind(item)
            is Item.Single -> (holder as SingleViewHolder).bind(item.language)
            is Item.SystemDefault -> (holder as SystemDefaultViewHolder).bind(item)
        }
    }

    private var isEnableClick: Boolean = false
    fun setVisibleLavClick(isEnable: Boolean = false) {
        isEnableClick = isEnable
        notifyItemRangeChanged(0, 10)
    }

    inner class GroupViewHolder(private val binding: ItemLangV3GroupBinding) :
        RecyclerView.ViewHolder(binding.root) {

        fun bind(group: Item.Group) {
            binding.lavClick.isVisible = (bindingAdapterPosition == 0) && isEnableClick
            binding.tvGroupName.text = group.parentName
            binding.imgGroupFlag.setImageResource(group.flagId)
            if (isEnabled) {
                binding.imgGroupFlag.unlock()
            } else {
                binding.imgGroupFlag.locked()
            }
            bindOverlapFlags(group.subItems)
            applyExpandState(group)

            binding.llGroupHeader.setOnClickListener {
                if (!group.isExpanded) {
                    items.forEachIndexed { index, item ->
                        if (item is Item.Group && item !== group && item.isExpanded) {
                            item.isExpanded = false
                            notifyItemChanged(index)
                        }
                    }
                }
                onSelectedHeader(group.parentName)
                group.isExpanded = !group.isExpanded
                applyExpandState(group)
            }
        }

        private fun bindOverlapFlags(subItems: List<LanguageGroupItem>) {
            val context = binding.root.context
            val offsetPx = TypedValue.applyDimension(
                TypedValue.COMPLEX_UNIT_DIP, 11f, context.resources.displayMetrics
            ).toInt()
            val flagViews = listOf(binding.imgSubFlag1, binding.imgSubFlag2, binding.imgSubFlag3)

            flagViews.forEachIndexed { i, iv ->
                if (i < subItems.size) {
                    iv.visible()
                    iv.setImageResource(subItems[i].flagId)
                    if (isEnabled) {
                        iv.unlock()
                    } else {
                        iv.locked()
                    }
                    (iv.layoutParams as FrameLayout.LayoutParams).apply {
                        marginStart = i * offsetPx
                    }
                    iv.requestLayout()
                } else {
                    iv.gone()
                }
            }
        }

        private fun applyExpandState(group: Item.Group) {
            if (group.isExpanded) {
                binding.llSubItems.visible()
                binding.imgChevron.setImageResource(R.drawable.ic_lang_chevron_up)
                populateSubItems(group)
            } else {
                binding.llSubItems.gone()
                binding.imgChevron.setImageResource(R.drawable.ic_lang_chevron_down)
            }
        }

        private fun populateSubItems(group: Item.Group) {
            binding.llSubItems.removeAllViews()
            group.subItems.forEach { lang ->
                val subBinding = ItemLangV3SubBinding.inflate(
                    LayoutInflater.from(binding.root.context),
                    binding.llSubItems,
                    false
                )
                subBinding.tvSubName.text = lang.name
                subBinding.imgSubFlag.setImageResource(lang.flagId)
                subBinding.imgSubSelect.isSelected = selectedLanguage?.code == lang.code

                subBinding.root.setOnClickListener {
                    if (!isEnabled) return@setOnClickListener
                    selectedLanguage = lang
                    isSystemDefaultSelected = false
                    onLanguageSelected(lang)
                    notifyDataSetChanged()
                }
                if (isEnabled) {
                    subBinding.imgSubFlag.unlock()
                } else {
                    subBinding.imgSubFlag.locked()
                }
                binding.llSubItems.addView(subBinding.root)
            }
        }
    }

    inner class SingleViewHolder(private val binding: ItemLangV3SingleBinding) :
        RecyclerView.ViewHolder(binding.root) {

        fun bind(lang: LanguageGroupItem) {
            binding.tvName.text = lang.name

            binding.imgFlag.setImageResource(lang.flagId)
            binding.imgSelect.isSelected = selectedLanguage?.code == lang.code
            binding.root.isSelected = selectedLanguage?.code == lang.code
            if (isEnabled) {
                binding.imgFlag.unlock()
            } else {
                binding.imgFlag.locked()
            }
            binding.llSingleItem.setOnClickListener {
                if (!isEnabled) return@setOnClickListener
                if (selectedLanguage?.code != lang.code) {
                    selectedLanguage = lang
                    isSystemDefaultSelected = false
                    notifyDataSetChanged()
                }
                onLanguageSelected(lang)
            }
        }
    }

    inner class SystemDefaultViewHolder(private val binding: ItemLangV3SystemDefaultBinding) :
        RecyclerView.ViewHolder(binding.root) {

        fun bind(item: Item.SystemDefault) {
            binding.imgSystemDefaultSelect.isSelected = isSystemDefaultSelected

            binding.llSystemDefault.setOnClickListener {
                if (!isEnabled) return@setOnClickListener
                if (!isSystemDefaultSelected) {
                    selectedLanguage = null
                    isSystemDefaultSelected = true
                    notifyDataSetChanged()
                }
                // Always fire, even on a re-tap of the already-selected item, so it can still advance the flow.
                onLanguageSelected(
                    LanguageGroupItem(
                        code = SYSTEM_DEFAULT_CODE,
                        name = "",
                        flagId = 0,
                        isDefault = true
                    )
                )
            }
        }
    }
}
