package com.ag.sampleadsfirstflow.notification.dialog

import android.graphics.Typeface
import android.os.Bundle
import android.text.Spannable
import android.text.SpannableString
import android.text.style.StyleSpan
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.DialogFragment
import com.ag.sampleadsfirstflow.R
import com.ag.sampleadsfirstflow.databinding.DialogNotiBinding

class NotificationDialog : DialogFragment() {

    private var _binding: DialogNotiBinding? = null
    private val binding get() = _binding!!

    private var onAcceptClick: () -> Unit = {}

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = DialogNotiBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val appName = getString(R.string.app_name)
        val fullText = getString(R.string.allow) + " $appName  " + getString(R.string.to_send_noti)
        val spannable = SpannableString(fullText)
        val start = fullText.indexOf(appName)
        val end = start + appName.length
        spannable.setSpan(StyleSpan(Typeface.BOLD), start, end, Spannable.SPAN_EXCLUSIVE_EXCLUSIVE)
        binding.tvDescription.text = spannable

        binding.btnAccept.setOnClickListener {
            onAcceptClick()
            dismiss()
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    fun setOnAcceptClick(onClick: () -> Unit) = apply {
        this.onAcceptClick = onClick
    }
}
