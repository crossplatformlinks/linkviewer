import android.graphics.pdf.PdfRenderer
fun test() {
    val methods = PdfRenderer.Page::class.java.methods.map { it.name }
    println(methods)
}
