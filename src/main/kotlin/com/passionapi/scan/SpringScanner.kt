package com.passionapi.scan

import com.intellij.ide.highlighter.JavaFileType
import com.intellij.openapi.project.Project
import com.intellij.openapi.roots.ProjectFileIndex
import com.intellij.openapi.util.text.StringUtil
import com.intellij.openapi.vfs.VirtualFile
import com.intellij.psi.PsiAnnotation
import com.intellij.psi.PsiClass
import com.intellij.psi.PsiJavaFile
import com.intellij.psi.PsiManager
import com.intellij.psi.PsiMethod
import com.intellij.psi.PsiModifier
import com.intellij.psi.search.FileTypeIndex
import com.intellij.psi.search.GlobalSearchScope
import com.passionapi.model.ApiEndpoint
import com.passionapi.params.JsonSampleBuilder
import com.passionapi.params.ParamResolver

/**
 * 扫描项目源码中的 Spring MVC 与 JAX-RS 接口。
 */
class SpringScanner(private val project: Project, private val includeTests: Boolean) {

    private val resolver = ParamResolver(project, JsonSampleBuilder(project))

    fun scan(onProgress: (Int, Int) -> Unit): List<ApiEndpoint> {
        val scope = GlobalSearchScope.projectScope(project)
        val fileIndex = ProjectFileIndex.getInstance(project)
        val files = FileTypeIndex.getFiles(JavaFileType.INSTANCE, scope)
            .filter { fileIndex.isInSourceContent(it) && (includeTests || !fileIndex.isInTestSourceContent(it)) }
            .sortedBy { it.path }
        return scanFiles(files, onProgress)
    }

    /** 只扫描指定的源码文件，供增量扫描使用。 */
    fun scanFiles(files: List<VirtualFile>, onProgress: (Int, Int) -> Unit): List<ApiEndpoint> {
        if (files.isEmpty()) {
            onProgress(0, 0)
            return emptyList()
        }

        val fileIndex = ProjectFileIndex.getInstance(project)
        val endpoints = mutableListOf<ApiEndpoint>()
        val ids = mutableSetOf<String>()

        files.forEachIndexed { index, virtualFile ->
            val module = fileIndex.getModuleForFile(virtualFile)?.name.orEmpty()
            val psiFile = PsiManager.getInstance(project).findFile(virtualFile) as? PsiJavaFile
            if (psiFile != null) {
                psiFile.classes.forEach { psiClass ->
                    processClass(psiClass, module, virtualFile, psiFile, endpoints, ids)
                }
            }
            if (index % 20 == 0 || index == files.lastIndex) {
                onProgress(index + 1, files.size)
            }
        }

        return endpoints
    }

    private fun processClass(
        psiClass: PsiClass,
        module: String,
        virtualFile: VirtualFile,
        psiFile: PsiJavaFile,
        out: MutableList<ApiEndpoint>,
        ids: MutableSet<String>
    ) {
        if (Ann.has(psiClass, "RestController", "Controller")) {
            scanSpringClass(psiClass, module, virtualFile, psiFile, out, ids)
        }
        if (Ann.annotation(psiClass, "Path") != null) {
            scanJaxRsClass(psiClass, module, virtualFile, psiFile, out, ids)
        }
        psiClass.innerClasses.forEach { inner ->
            processClass(inner, module, virtualFile, psiFile, out, ids)
        }
    }

    private fun scanSpringClass(
        psiClass: PsiClass,
        module: String,
        virtualFile: VirtualFile,
        psiFile: PsiJavaFile,
        out: MutableList<ApiEndpoint>,
        ids: MutableSet<String>
    ) {
        val classMapping = Ann.annotation(psiClass, "RequestMapping")
        val classPaths = Ann.stringsValue(classMapping, "value", "path").ifEmpty { listOf("") }

        val methods = psiClass.methods
        methods.forEach { method ->
            if (method.hasModifierProperty(PsiModifier.STATIC)) return@forEach
            val mapping = Ann.annotations(method).firstOrNull { Ann.shortName(it) in Ann.MAPPINGS }
                ?: return@forEach

            val mappingName = Ann.shortName(mapping)
            val verbs = if (mappingName == "RequestMapping") {
                Ann.enumNames(mapping, "method").ifEmpty { listOf("GET") }
            } else {
                listOf(mappingName.removeSuffix("Mapping").uppercase())
            }
            val methodPaths = Ann.stringsValue(mapping, "value", "path").ifEmpty { listOf("") }

            for (classPath in classPaths) {
                for (verb in verbs) {
                    for (methodPath in methodPaths) {
                        val resolved = resolver.resolve(method, listOf(verb), mapping)
                        addEndpoint(
                            psiClass = psiClass,
                            method = method,
                            module = module,
                            virtualFile = virtualFile,
                            psiFile = psiFile,
                            verb = verb,
                            classPath = classPath,
                            methodPath = methodPath,
                            params = resolved.params,
                            body = resolved.body,
                            contentType = resolved.contentType,
                            mapping = mapping,
                            out = out,
                            ids = ids
                        )
                    }
                }
            }
        }
    }

    private fun scanJaxRsClass(
        psiClass: PsiClass,
        module: String,
        virtualFile: VirtualFile,
        psiFile: PsiJavaFile,
        out: MutableList<ApiEndpoint>,
        ids: MutableSet<String>
    ) {
        val root = Ann.annotation(psiClass, "Path") ?: return
        val classPaths = Ann.stringsValue(root, "value", "path").ifEmpty { listOf("") }

        psiClass.methods.forEach { method ->
            if (method.hasModifierProperty(PsiModifier.STATIC)) return@forEach
            val verbAnnotation = Ann.annotations(method)
                .firstOrNull { Ann.shortName(it) in Ann.JAXRS_VERBS } ?: return@forEach
            val verb = Ann.shortName(verbAnnotation)
            val methodPath = Ann.stringValue(Ann.annotation(method, "Path"), "value", "path").orEmpty()
            val resolved = resolver.resolveJaxRs(method, verb)

            for (classPath in classPaths) {
                addEndpoint(
                    psiClass = psiClass,
                    method = method,
                    module = module,
                    virtualFile = virtualFile,
                    psiFile = psiFile,
                    verb = verb,
                    classPath = classPath,
                    methodPath = methodPath,
                    params = resolved.params,
                    body = resolved.body,
                    contentType = resolved.contentType,
                    mapping = verbAnnotation,
                    out = out,
                    ids = ids
                )
            }
        }
    }

    private fun addEndpoint(
        psiClass: PsiClass,
        method: PsiMethod,
        module: String,
        virtualFile: VirtualFile,
        psiFile: PsiJavaFile,
        verb: String,
        classPath: String,
        methodPath: String,
        params: List<com.passionapi.model.ApiParam>,
        body: com.passionapi.model.BodySample?,
        contentType: String,
        mapping: PsiAnnotation?,
        out: MutableList<ApiEndpoint>,
        ids: MutableSet<String>
    ) {
        val fullPath = joinPaths(classPath, methodPath)
        val doc = DocParser.parse(method.docComment)
        val operation = Ann.annotation(method, "Operation")
        val apiOperation = Ann.annotation(method, "ApiOperation")

        val summary = sequenceOf(
            Ann.stringValue(operation, "summary"),
            Ann.stringValue(apiOperation, "value"),
            doc.summary
        ).firstOrNull { !it.isNullOrBlank() }.orEmpty()

        val description = sequenceOf(
            Ann.stringValue(operation, "description"),
            Ann.stringValue(apiOperation, "notes"),
            doc.description
        ).firstOrNull { !it.isNullOrBlank() }.orEmpty()

        val declaredConsumes = Ann.stringsValue(mapping, "consumes").firstOrNull { it.isNotBlank() }
        val effectiveContentType = if (params.any { it.location == "form" }) {
            "application/x-www-form-urlencoded"
        } else {
            declaredConsumes ?: contentType
        }

        val controllerSimpleName = psiClass.name ?: "Controller"
        val tag = Ann.stringValue(Ann.annotation(psiClass, "Tag"), "name")
            ?: Ann.stringsValue(Ann.annotation(psiClass, "Api"), "tags").firstOrNull()
            ?: controllerSimpleName.removeSuffix("Controller")

        val key = "${psiClass.qualifiedName}#${method.name}#$verb#$fullPath"
        var id = Integer.toHexString(key.hashCode())
        var suffix = 1
        while (ids.contains(id)) {
            id = Integer.toHexString(key.hashCode()) + "-" + suffix
            suffix++
        }
        ids.add(id)

        val offset = method.textOffset
        val line = StringUtil.offsetToLineNumber(psiFile.text, offset) + 1

        out += ApiEndpoint(
            id = id,
            module = module,
            controller = controllerSimpleName,
            controllerClass = psiClass.qualifiedName ?: controllerSimpleName,
            controllerPath = classPath,
            methodName = method.name,
            httpMethod = verb,
            path = fullPath,
            summary = summary,
            description = description,
            params = params.toMutableList(),
            bodyClass = body?.className.orEmpty(),
            bodyJson = body?.plain.orEmpty(),
            bodyJsonAnnotated = body?.annotated.orEmpty(),
            contentType = effectiveContentType,
            returnType = method.returnType?.presentableText ?: "void",
            deprecated = Ann.has(method, "Deprecated"),
            filePath = virtualFile.path,
            line = line,
            offset = offset,
            tags = mutableListOf(tag)
        )
    }

    private fun joinPaths(classPath: String, methodPath: String): String {
        val left = classPath.trim().trimEnd('/')
        val right = methodPath.trim().trimStart('/')
        val joined = when {
            left.isEmpty() && right.isEmpty() -> "/"
            left.isEmpty() -> "/$right"
            right.isEmpty() -> left
            else -> "$left/$right"
        }
        return if (joined.startsWith("/")) joined else "/$joined"
    }
}
