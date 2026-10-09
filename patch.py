import os
import re

file_path = "app/src/main/java/com/linkecosystem/linkviewer/ui/browser/BrowserDialogFragment.kt"
with open(file_path, "r") as f:
    content = f.read()

active_stats_code = """
data class ActiveDownloadStats(
    var receivedBytes: Long = 0L,
    var totalBytes: Long = 0L,
    var speedBytesPerSec: Long = 0L,
    var remainingSecs: Long = -1L
)

object BrowserDownloadsManager {
    val activeStats = java.util.concurrent.ConcurrentHashMap<Long, ActiveDownloadStats>()
    
    fun formatSize(bytes: Long): String {
        if (bytes < 1024) return "$bytes B"
        val kb = bytes / 1024.0
        if (kb < 1024) return String.format("%.1f KB", kb)
        val mb = kb / 1024.0
        if (mb < 1024) return String.format("%.2f MB", mb)
        return String.format("%.2f GB", mb / 1024.0)
    }
}
"""

content = content.replace("class BrDownloadAdapter(", active_stats_code + "\nclass BrDownloadAdapter(")

old_adapter = """class BrDownloadAdapter(
    private val downloads: List<DownloadEntry>,
    private val onOpen: (DownloadEntry) -> Unit,
    private val onDelete: (DownloadEntry) -> Unit
) : RecyclerView.Adapter<BrDownloadAdapter.VH>() {

    inner class VH(val v: View) : RecyclerView.ViewHolder(v)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
        val v = LayoutInflater.from(parent.context).inflate(android.R.layout.simple_list_item_2, parent, false)
        return VH(v)
    }

    override fun getItemCount() = downloads.size

    override fun onBindViewHolder(holder: VH, position: Int) {
        val d = downloads[position]
        holder.v.findViewById<TextView>(android.R.id.text1).apply {
            text = d.filename; setTextColor(context.getColor(R.color.br_text)); textSize = 14.5f
        }
        holder.v.findViewById<TextView>(android.R.id.text2).apply {
            val kb = d.sizeBytes / 1024
            text = "${d.status} — ${if (kb > 1024) "${kb/1024} MB" else "$kb KB"}"
            setTextColor(context.getColor(R.color.br_muted)); textSize = 12.5f
        }
        holder.v.setOnClickListener { if (d.status == "completed") onOpen(d) }
        holder.v.setOnLongClickListener { onDelete(d); true }
    }
}"""

new_adapter = """class BrDownloadAdapter(
    private val downloads: List<DownloadEntry>,
    private val onOpen: (DownloadEntry) -> Unit,
    private val onDelete: (DownloadEntry) -> Unit
) : RecyclerView.Adapter<BrDownloadAdapter.VH>() {

    private val handler = android.os.Handler(android.os.Looper.getMainLooper())
    private val updateRunnable = object : Runnable {
        override fun run() {
            var needsUpdate = false
            for (d in downloads) {
                if (d.status == "downloading" || BrowserDownloadsManager.activeStats.containsKey(d.id)) {
                    needsUpdate = true
                    break
                }
            }
            if (needsUpdate) {
                notifyDataSetChanged()
                handler.postDelayed(this, 1000)
            }
        }
    }

    override fun onAttachedToRecyclerView(recyclerView: RecyclerView) {
        super.onAttachedToRecyclerView(recyclerView)
        handler.post(updateRunnable)
    }

    override fun onDetachedFromRecyclerView(recyclerView: RecyclerView) {
        super.onDetachedFromRecyclerView(recyclerView)
        handler.removeCallbacks(updateRunnable)
    }

    inner class VH(val v: LinearLayout, val tvName: TextView, val tvDetails: TextView, val pb: ProgressBar) : RecyclerView.ViewHolder(v)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
        val ctx = parent.context
        val layout = LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(40, 30, 40, 30)
            layoutParams = ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
            setBackgroundResource(R.drawable.bg_br_ripple)
            isClickable = true
            isFocusable = true
        }
        val tvName = TextView(ctx).apply {
            setTextColor(ctx.getColor(R.color.br_text))
            textSize = 14.5f
            maxLines = 2
            ellipsize = android.text.TextUtils.TruncateAt.END
        }
        val pb = ProgressBar(ctx, null, android.R.attr.progressBarStyleHorizontal).apply {
            progressTintList = android.content.res.ColorStateList.valueOf(ctx.getColor(R.color.br_accent))
            setPadding(0, 16, 0, 16)
        }
        val tvDetails = TextView(ctx).apply {
            setTextColor(ctx.getColor(R.color.br_muted))
            textSize = 12.5f
        }
        layout.addView(tvName)
        layout.addView(pb)
        layout.addView(tvDetails)
        return VH(layout, tvName, tvDetails, pb)
    }

    override fun getItemCount() = downloads.size

    override fun onBindViewHolder(holder: VH, position: Int) {
        val d = downloads[position]
        holder.tvName.text = d.filename

        val stats = BrowserDownloadsManager.activeStats[d.id]
        if (d.status == "downloading" && stats != null) {
            holder.pb.visibility = View.VISIBLE
            val total = if (stats.totalBytes > 0) stats.totalBytes else d.sizeBytes
            val received = stats.receivedBytes
            
            if (total > 0) {
                holder.pb.isIndeterminate = false
                holder.pb.max = 100
                val pct = if (total > 0) (received * 100 / total).toInt() else 0
                holder.pb.progress = pct
                
                val speedStr = BrowserDownloadsManager.formatSize(stats.speedBytesPerSec) + "/s"
                val sizeStr = "${BrowserDownloadsManager.formatSize(received)} / ${BrowserDownloadsManager.formatSize(total)}"
                val timeStr = if (stats.remainingSecs >= 0) "${stats.remainingSecs / 60}m ${stats.remainingSecs % 60}s left" else "Calculating..."
                holder.tvDetails.text = "Downloading... $pct%\n$sizeStr — $speedStr — $timeStr"
            } else {
                holder.pb.isIndeterminate = true
                val speedStr = BrowserDownloadsManager.formatSize(stats.speedBytesPerSec) + "/s"
                holder.tvDetails.text = "Downloading...\n${BrowserDownloadsManager.formatSize(received)} — $speedStr"
            }
        } else {
            holder.pb.visibility = View.GONE
            val total = if (d.sizeBytes > 0) d.sizeBytes else d.receivedBytes
            holder.tvDetails.text = "${d.status.replaceFirstChar { it.uppercase() }} — ${BrowserDownloadsManager.formatSize(total)}"
        }

        holder.v.setOnClickListener { if (d.status == "completed") onOpen(d) }
        holder.v.setOnLongClickListener { onDelete(d); true }
    }
}"""
content = content.replace(old_adapter, new_adapter)

old_dl_listener = """        // Download listener — intercept and save in-app
        wv.setDownloadListener { url, userAgent, contentDisposition, mimeType, contentLength ->
            val filename = resolveFilename(url, contentDisposition, mimeType)
            val rowId = downloadDb.insert(url, filename, contentLength, "downloading")
            showBrToast("Downloading $filename")
            binding.downloadsDot.isVisible = true

            val ctx = requireContext().applicationContext
            Thread {
                val destDir  = File(ctx.getExternalFilesDir(null), "downloads").also { it.mkdirs() }
                val destFile = uniqueFile(destDir, filename)
                var received = 0L
                try {
                    val conn = URL(url).openConnection() as HttpURLConnection
                    conn.setRequestProperty("User-Agent", userAgent)
                    conn.setRequestProperty("Cookie", CookieManager.getInstance().getCookie(url))
                    conn.connect()
                    FileOutputStream(destFile).use { out ->
                        conn.inputStream.use { inp ->
                            val buf = ByteArray(8192)
                            var n: Int
                            while (inp.read(buf).also { n = it } != -1) {
                                out.write(buf, 0, n); received += n
                                downloadDb.updateProgress(rowId, received)
                            }
                        }
                    }
                    downloadDb.updateStatus(rowId, "completed", received)
                    activity?.runOnUiThread {
                        showBrToast("$filename downloaded")
                        binding.downloadsDot.isVisible = false
                        if (showingDownloadFiles && activePanel == binding.panelDownloads) refreshDownloadsFiles()
                    }
                } catch (e: Exception) {
                    downloadDb.updateStatus(rowId, "failed", received)
                    activity?.runOnUiThread {
                        showBrToast("$filename failed")
                        binding.downloadsDot.isVisible = false
                    }
                }
            }.start()
        }"""

new_dl_listener = """        // Download listener — intercept and save in-app
        wv.setDownloadListener { dlUrl, userAgent, contentDisposition, mimeType, contentLength ->
            val ctx = requireContext().applicationContext
            Thread {
                var finalUrl = dlUrl
                var finalFilename = resolveFilename(dlUrl, contentDisposition, mimeType)
                var finalTotal = contentLength
                var destFile: File? = null
                var rowId = -1L
                
                try {
                    var conn = URL(finalUrl).openConnection() as HttpURLConnection
                    conn.setRequestProperty("User-Agent", userAgent)
                    val ck = CookieManager.getInstance().getCookie(dlUrl)
                    if (ck != null) conn.setRequestProperty("Cookie", ck)
                    conn.instanceFollowRedirects = false
                    conn.connect()
                    
                    var redirects = 0
                    while ((conn.responseCode == 301 || conn.responseCode == 302 || conn.responseCode == 303 || conn.responseCode == 307 || conn.responseCode == 308) && redirects < 10) {
                        val loc = conn.getHeaderField("Location")
                        if (loc != null) {
                            finalUrl = loc
                            conn = URL(finalUrl).openConnection() as HttpURLConnection
                            conn.setRequestProperty("User-Agent", userAgent)
                            val ck2 = CookieManager.getInstance().getCookie(finalUrl)
                            if (ck2 != null) conn.setRequestProperty("Cookie", ck2)
                            conn.instanceFollowRedirects = false
                            conn.connect()
                        } else {
                            break
                        }
                        redirects++
                    }
                    
                    val cDisp = conn.getHeaderField("Content-Disposition")
                    val len = conn.contentLengthLong
                    if (len > 0) finalTotal = len
                    finalFilename = resolveFilename(finalUrl, cDisp ?: contentDisposition, conn.contentType ?: mimeType)
                    
                    val destDir = File(ctx.getExternalFilesDir(null), "downloads").also { it.mkdirs() }
                    destFile = uniqueFile(destDir, finalFilename)
                    
                    rowId = downloadDb.insert(finalUrl, finalFilename, finalTotal, "downloading")
                    val stats = ActiveDownloadStats(totalBytes = finalTotal)
                    BrowserDownloadsManager.activeStats[rowId] = stats
                    
                    activity?.runOnUiThread {
                        showBrToast("Downloading $finalFilename")
                        binding.downloadsDot.isVisible = true
                        if (showingDownloadFiles && activePanel == binding.panelDownloads) refreshDownloadsFiles()
                    }
                    
                    var received = 0L
                    var lastUpdate = System.currentTimeMillis()
                    var lastReceived = 0L
                    
                    FileOutputStream(destFile).use { out ->
                        conn.inputStream.use { inp ->
                            val buf = ByteArray(8192)
                            var n: Int
                            while (inp.read(buf).also { n = it } != -1) {
                                out.write(buf, 0, n); received += n
                                
                                val now = System.currentTimeMillis()
                                val dt = now - lastUpdate
                                if (dt >= 500) { 
                                    val spd = ((received - lastReceived) * 1000) / dt
                                    stats.receivedBytes = received
                                    stats.speedBytesPerSec = spd
                                    if (spd > 0 && finalTotal > 0) {
                                        stats.remainingSecs = (finalTotal - received) / spd
                                    }
                                    lastUpdate = now
                                    lastReceived = received
                                    downloadDb.updateProgress(rowId, received)
                                }
                            }
                        }
                    }
                    
                    downloadDb.updateStatus(rowId, "completed", received)
                    BrowserDownloadsManager.activeStats.remove(rowId)
                    
                    activity?.runOnUiThread {
                        showBrToast("$finalFilename downloaded")
                        binding.downloadsDot.isVisible = false
                        if (showingDownloadFiles && activePanel == binding.panelDownloads) refreshDownloadsFiles()
                    }
                } catch (e: Exception) {
                    if (rowId != -1L) {
                        downloadDb.updateStatus(rowId, "failed", BrowserDownloadsManager.activeStats[rowId]?.receivedBytes ?: 0L)
                        BrowserDownloadsManager.activeStats.remove(rowId)
                    }
                    activity?.runOnUiThread {
                        showBrToast("$finalFilename failed")
                        binding.downloadsDot.isVisible = false
                        if (showingDownloadFiles && activePanel == binding.panelDownloads) refreshDownloadsFiles()
                    }
                }
            }.start()
        }"""
content = content.replace(old_dl_listener, new_dl_listener)

with open(file_path, "w") as f:
    f.write(content)

print("Patch applied successfully.")
