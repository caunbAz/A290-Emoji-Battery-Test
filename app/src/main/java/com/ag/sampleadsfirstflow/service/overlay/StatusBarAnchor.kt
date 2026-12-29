package com.ag.sampleadsfirstflow.service.overlay

/**
 * Chỉnh vị trí cửa sổ overlay: gốc toạ độ cửa sổ có thể lệch khỏi y = 0 trên máy tai thỏ / HyperOS nên đo vị trí thật rồi bù.
 */
object StatusBarAnchor {

    /** Kết quả một bước chỉnh vị trí cửa sổ trên một trục: [offset] độ lệch gốc toạ độ, [requested] x/y cần yêu cầu, [done] = dừng chỉnh. */
    data class CorrectionStep(val offset: Int, val requested: Int, val done: Boolean)

    /** Giá trị x/y cần yêu cầu để cửa sổ rơi đúng [desired] khi gốc toạ độ lệch [offset]. */
    fun requestedPosition(desired: Int, offset: Int): Int = desired - offset

    /**
     * Một bước chỉnh vị trí trên một trục, dựa vào vị trí thật [actual] (getLocationOnScreen) của cửa sổ đang yêu cầu [requested]:
     * - đã đúng [desired] → chấp nhận độ lệch hiện tại (done);
     * - đã chỉnh [attempts] lần mà vẫn lệch (ROM kẹp vị trí vào màn hình, độ lệch không ổn định) → bỏ độ lệch thử,
     *   quay về [acceptedOffset] đã biết là tốt và hiện nguyên trạng (done);
     * - ngược lại → thử độ lệch mới = actual − requested.
     */
    fun correctionStep(desired: Int, requested: Int, actual: Int, acceptedOffset: Int, attempts: Int, maxAttempts: Int): CorrectionStep {
        if (actual == desired) return CorrectionStep(desired - requested, requested, done = true)
        if (attempts >= maxAttempts) {
            return CorrectionStep(acceptedOffset, requestedPosition(desired, acceptedOffset), done = true)
        }
        val candidate = actual - requested
        return CorrectionStep(candidate, requestedPosition(desired, candidate), done = false)
    }
}
