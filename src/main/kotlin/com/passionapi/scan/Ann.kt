package com.passionapi.scan

import com.intellij.openapi.project.Project
import com.intellij.psi.JavaPsiFacade
import com.intellij.psi.PsiAnnotation
import com.intellij.psi.PsiAnnotationMemberValue
import com.intellij.psi.PsiArrayInitializerMemberValue
import com.intellij.psi.PsiField
import com.intellij.psi.PsiLiteralExpression
import com.intellij.psi.PsiModifierListOwner
import com.intellij.psi.PsiReferenceExpression

/**
 * 注解读取工具：不依赖注解是否已经在 classpath 中解析成功，
 * 也兼容常量、数组、枚举写法。
 */
object Ann {

    val CONTROLLERS = setOf("RestController", "Controller")
    val MAPPINGS = setOf("RequestMapping", "GetMapping", "PostMapping", "PutMapping", "DeleteMapping", "PatchMapping")
    val JAXRS_VERBS = setOf("GET", "POST", "PUT", "DELETE", "PATCH", "HEAD", "OPTIONS")

    fun shortName(annotation: PsiAnnotation): String {
        val qualified = annotation.qualifiedName
        if (!qualified.isNullOrBlank()) return qualified.substringAfterLast('.')
        return annotation.nameReferenceElement?.text?.substringAfterLast('.') ?: ""
    }

    fun annotations(owner: PsiModifierListOwner): List<PsiAnnotation> =
        owner.modifierList?.annotations?.toList().orEmpty()

    fun annotation(owner: PsiModifierListOwner, vararg names: String): PsiAnnotation? =
        annotations(owner).firstOrNull { shortName(it) in names }

    fun has(owner: PsiModifierListOwner, vararg names: String): Boolean =
        annotation(owner, *names) != null

    fun stringValue(annotation: PsiAnnotation?, vararg attrs: String): String? {
        annotation ?: return null
        for (attr in attrs) {
            val value = annotation.findAttributeValue(attr) ?: continue
            val text = evalString(value, annotation.project)
            if (text != null) return text
        }
        return null
    }

    fun stringsValue(annotation: PsiAnnotation?, vararg attrs: String): List<String> {
        annotation ?: return emptyList()
        for (attr in attrs) {
            val value = annotation.findAttributeValue(attr) ?: continue
            val values = when (value) {
                is PsiArrayInitializerMemberValue ->
                    value.initializers.mapNotNull { evalString(it, annotation.project) }
                else -> listOfNotNull(evalString(value, annotation.project))
            }
            if (values.isNotEmpty()) return values
        }
        return emptyList()
    }

    fun boolValue(annotation: PsiAnnotation?, attr: String, default: Boolean): Boolean {
        annotation ?: return default
        val expr = annotation.findAttributeValue(attr) ?: return default
        val evaluated = JavaPsiFacade.getInstance(annotation.project)
            .constantEvaluationHelper.computeConstantExpression(expr) as? Boolean
        if (evaluated != null) return evaluated
        return when (expr.text.trim()) {
            "true" -> true
            "false" -> false
            else -> default
        }
    }

    fun enumNames(annotation: PsiAnnotation?, attr: String): List<String> {
        annotation ?: return emptyList()
        val expr = annotation.findAttributeValue(attr) ?: return emptyList()
        return expr.text.split(',')
            .map { it.trim().trim('{', '}').substringAfterLast('.').trim() }
            .filter { it.isNotBlank() }
    }

    private fun evalString(expr: PsiAnnotationMemberValue, project: Project): String? {
        when (expr) {
            is PsiLiteralExpression -> return expr.value as? String
            is PsiArrayInitializerMemberValue ->
                return expr.initializers.firstOrNull()?.let { evalString(it, project) }
            is PsiReferenceExpression -> {
                val field = expr.resolve() as? PsiField
                val initializer = field?.initializer
                if (initializer != null) {
                    val value = JavaPsiFacade.getInstance(project)
                        .constantEvaluationHelper
                        .computeConstantExpression(initializer)
                    if (value is String) return value
                }
            }
        }
        val value = JavaPsiFacade.getInstance(project)
            .constantEvaluationHelper
            .computeConstantExpression(expr)
        return value as? String
    }
}
