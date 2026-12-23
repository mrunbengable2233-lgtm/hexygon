-keepattributes SourceFile,LineNumberTable

# 仅保留运行期经由 valueOf(String) 解析的持久化枚举字段，其余应用枚举交给 R8 拆箱优化。
-keepclassmembers enum com.github.zly2006.zhihu.viewmodel.filter.KeywordScope {
    <fields>;
}
-keepclassmembers enum com.github.zly2006.zhihu.viewmodel.filter.KeywordType {
    <fields>;
}
-keepclassmembers enum com.github.zly2006.zhihu.viewmodel.local.CrawlingReason {
    <fields>;
}
-keepclassmembers enum com.github.zly2006.zhihu.viewmodel.local.CrawlingStatus {
    <fields>;
}
-keepclassmembers enum com.github.zly2006.zhihu.reading.ReadingTemplateField {
    <fields>;
}

-dontwarn javax.annotation.Nullable
-dontwarn javax.annotation.ParametersAreNonnullByDefault
-dontwarn org.conscrypt.Conscrypt
-dontwarn org.slf4j.impl.StaticLoggerBinder
-dontwarn com.google.re2j.Matcher
-dontwarn com.google.re2j.Pattern
