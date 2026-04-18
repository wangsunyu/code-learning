package com.example.day03;

import javax.annotation.processing.AbstractProcessor;
import javax.annotation.processing.RoundEnvironment;
import javax.annotation.processing.SupportedAnnotationTypes;
import javax.annotation.processing.SupportedSourceVersion;
import javax.lang.model.SourceVersion;
import javax.lang.model.element.ElementKind;
import javax.lang.model.element.Modifier;
import javax.lang.model.element.TypeElement;
import javax.lang.model.element.VariableElement;
import javax.tools.Diagnostic;
import javax.tools.JavaFileObject;
import java.io.IOException;
import java.io.PrintWriter;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 最小化注解处理器，为 @BindView 生成 *ViewBinding 类。
 * 真实项目应使用 JavaPoet；这里直接写源码以展示核心机制。
 */
@SupportedAnnotationTypes("com.example.day03.BindView")
@SupportedSourceVersion(SourceVersion.RELEASE_17)
public class BindViewProcessor extends AbstractProcessor {

    @Override
    public boolean process(Set<? extends TypeElement> annotations, RoundEnvironment roundEnv) {
        Map<TypeElement, List<VariableElement>> grouped =
                roundEnv.getElementsAnnotatedWith(BindView.class).stream()
                        .filter(e -> e.getKind() == ElementKind.FIELD)
                        .map(e -> (VariableElement) e)
                        .collect(Collectors.groupingBy(e -> (TypeElement) e.getEnclosingElement()));

        for (Map.Entry<TypeElement, List<VariableElement>> entry : grouped.entrySet()) {
            TypeElement enclosing = entry.getKey();
            List<VariableElement> fields = entry.getValue();
            if (!validateFields(fields)) {
                return true;
            }
            try {
                generateBindingClass(enclosing, fields);
            } catch (IOException e) {
                processingEnv.getMessager().printMessage(Diagnostic.Kind.ERROR,
                        "Failed to generate binding: " + e.getMessage(), enclosing);
            }
        }
        return true;
    }

    private boolean validateFields(List<VariableElement> fields) {
        boolean valid = true;
        for (VariableElement f : fields) {
            if (f.getModifiers().contains(Modifier.PRIVATE) || f.getModifiers().contains(Modifier.STATIC)) {
                processingEnv.getMessager().printMessage(Diagnostic.Kind.ERROR,
                        "@BindView fields must not be private or static", f);
                valid = false;
            }
        }
        return valid;
    }

    private void generateBindingClass(TypeElement enclosing, List<VariableElement> fields) throws IOException {
        String pkg = processingEnv.getElementUtils().getPackageOf(enclosing).getQualifiedName().toString();
        String targetClass = enclosing.getSimpleName().toString();
        String bindingClass = targetClass + "_ViewBinding";

        JavaFileObject file = processingEnv.getFiler().createSourceFile(
                pkg.isEmpty() ? bindingClass : pkg + "." + bindingClass, enclosing);

        try (PrintWriter out = new PrintWriter(file.openWriter())) {
            if (!pkg.isEmpty()) {
                out.println("package " + pkg + ";");
                out.println();
            }
            out.println("import android.view.View;");
            out.println();
            out.println("public final class " + bindingClass + " {");
            out.println("    public " + bindingClass + "(" + targetClass + " target, View source) {");
            for (VariableElement f : fields) {
                String fieldName = f.getSimpleName().toString();
                int id = f.getAnnotation(BindView.class).value();
                out.println("        target." + fieldName + " = source.findViewById(" + id + ");");
            }
            out.println("    }");
            out.println("}");
        }
    }
}
