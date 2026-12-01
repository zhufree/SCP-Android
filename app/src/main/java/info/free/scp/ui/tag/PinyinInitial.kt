package info.free.scp.ui.tag

import android.icu.text.AlphabeticIndex
import android.os.Build
import androidx.annotation.RequiresApi
import java.util.Locale

/**
 * 汉字的拼音首字母。API 24 起用系统 ICU 的中文索引；更低版本没有可用接口，汉字统一归到“中”。
 */
internal fun pinyinInitialResolver(): (String) -> String =
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) icuResolver() else { _ -> "中" }

@RequiresApi(Build.VERSION_CODES.N)
private fun icuResolver(): (String) -> String {
    val index = AlphabeticIndex<Any>(Locale.SIMPLIFIED_CHINESE)
        .addLabels(Locale.ENGLISH)
        .buildImmutableIndex()
    return { name ->
        val label = index.getBucket(index.getBucketIndex(name)).label
        if (label.length == 1 && label[0] in 'A'..'Z') label else OTHER_INITIAL
    }
}
