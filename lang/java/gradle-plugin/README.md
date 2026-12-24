# Avro Gradle plugin (in development)

Gradle plugin that generates Java code from Avro schemas

## Requirements
* Java 21 or higher
* Gradle 9 or higher

## Version
`0.0.2`

first beta

`0.0.5`

Possible breaking change: rename `CompileSchemaTask` to `CompileAvroSchemaTask`

Add logical type factories

Now released on Gradle plugin portal: https://plugins.gradle.org/plugin/eu.eventloopsoftware.avro-gradle-plugin

`0.0.7`

It is not needed to add `tasks.named("compileKotlin") { dependsOn(tasks.named("avroGenerateJavaClasses")) }` any more

`0.0.8`

Add `sourceZipFiles` property to add zip files which contain schema files

`0.1.0`

Add Avro Protocol support

`0.1.1`

Fix issue with Gradle multi project, where sources would not appear on the classpath

`0.1.2`

Fix minor bugs


## Usage

### Add avro extension
In `build.gradle.kts`:

### Add plugin

```kotlin
plugins {
    id("eu.eventloopsoftware.avro-gradle-plugin") version "0.1.2"
}
```
### Add Avro dependency

```kotlin
implementation("org.apache.avro:avro:1.12.1")
```

### Configure Avro Gradle plugin

```kotlin
avro {
    sourceDirectory = "src/main/avro"
    // Every property is described under "Configuration reference" below
}
```

### Generate Java classes

`./gradlew avroGenerateJavaClasses`

The plugin applies the `java` plugin and registers two tasks:

| Task                          | Reads                                      | Writes                        |
|-------------------------------|--------------------------------------------|-------------------------------|
| `avroGenerateJavaClasses`     | `sourceDirectory` and `sourceZipFiles`     | `build/<outputDirectory>`     |
| `avroGenerateTestJavaClasses` | `testSourceDirectory` and `sourceZipFiles` | `build/<testOutputDirectory>` |

The output directories are added to the `main` and `test` source sets, so compiling the Java or Kotlin code of the
project generates the classes first. No `dependsOn` is needed.

A schema file can reference a type that another schema file of the same task defines. The files are read together,
so their order does not matter.

A task runs again only when a schema file, a property or the classpath changed. It then empties its output directory
and generates every class again, so do not keep other files in that directory.

## Configuration reference

Every property belongs to the `avro` extension and applies to both tasks.

### Sources and output

| Property                | Default                       | Description                                                                      |
|-------------------------|-------------------------------|----------------------------------------------------------------------------------|
| `sourceDirectory`       | `src/main/avro`               | Directory with the schema and protocol files, relative to the project directory. |
| `testSourceDirectory`   | `src/test/avro`               | Directory with the schema and protocol files of the tests.                       |
| `sourceZipFiles`        | empty                         | Paths of ZIP or JAR files that contain schema and protocol files.                |
| `outputDirectory`       | `generated-sources-avro`      | Directory for the generated classes, relative to the build directory.            |
| `testOutputDirectory`   | `generated-test-sources-avro` | Directory for the generated test classes, relative to the build directory.       |
| `includedSchemaFiles`   | `**/*.avsc`                   | Ant-style patterns of the schema files to read.                                  |
| `excludedSchemaFiles`   | empty                         | Ant-style patterns of the schema files to skip.                                  |
| `includedProtocolFiles` | `**/*.avpr`                   | Ant-style patterns of the protocol files to read.                                |
| `excludedProtocolFiles` | empty                         | Ant-style patterns of the protocol files to skip.                                |

### Generated code

| Property                               | Default                                          | Description                                                                                    |
|----------------------------------------|--------------------------------------------------|------------------------------------------------------------------------------------------------|
| `stringType`                           | `String`                                         | Java type of Avro strings: `CharSequence`, `String` or `Utf8`.                                 |
| `fieldVisibility`                      | `PRIVATE`                                        | Visibility of the fields: `PRIVATE` or `PUBLIC`, in any letter case.                           |
| `createSetters`                        | `true`                                           | Generates setters.                                                                             |
| `createOptionalGetters`                | `false`                                          | Adds `getOptional...()` methods that return `Optional`, next to the regular getters.           |
| `gettersReturnOptional`                | `false`                                          | Makes the regular getters return `Optional`.                                                   |
| `optionalGettersForNullableFieldsOnly` | `false`                                          | With `gettersReturnOptional`, only the getters of nullable fields return `Optional`.           |
| `enableDecimalLogicalType`             | `false`                                          | Uses `java.math.BigDecimal` for the `decimal` logical type instead of `java.nio.ByteBuffer`.   |
| `createNullSafeAnnotations`            | `false`                                          | Annotates getters and the parameters of constructors and setters as nullable or not null.      |
| `nullSafeAnnotationNullable`           | `org.jetbrains.annotations.Nullable`             | Annotation for nullable fields.                                                                |
| `nullSafeAnnotationNotNull`            | `org.jetbrains.annotations.NotNull`              | Annotation for fields that are not nullable.                                                   |
| `recordSpecificClass`                  | `org.apache.avro.specific.SpecificRecordBase`    | Class that the generated records extend.                                                       |
| `errorSpecificClass`                   | `org.apache.avro.specific.SpecificExceptionBase` | Class that the generated errors extend.                                                        |
| `templateDirectory`                    | the templates of the Avro compiler               | Directory with the Velocity templates, for example in the file system. It has to end with `/`. |

### Custom classes

| Property                     | Default | Description                                                                     |
|------------------------------|---------|---------------------------------------------------------------------------------|
| `customConversions`          | empty   | Names of the `org.apache.avro.Conversion` classes to use for logical types.     |
| `customLogicalTypeFactories` | empty   | Names of the `LogicalTypes.LogicalTypeFactory` classes to register.             |
| `velocityToolsClassesNames`  | empty   | Names of classes with an empty constructor that the Velocity templates can use. |

The FAQ below shows where these classes have to come from.

## Known limitations

* Avro IDL files (`.avdl`) are not read.
* A schema in `testSourceDirectory` cannot reference a type that a schema in `sourceDirectory` defines.


## Example project that uses the Apache Avro gradle-plugin
https://codeberg.org/frevib/use-gradle-plugin-test

## FAQ

#### How can I benefit from Kotlin's null safety?
Use `createNullSafeAnnotations = true` and Java getters will be annotated with 
`@org.jetbrains.annotations.NotNull`/ `@org.jetbrains.annotations.Nullable`. This way
Kotlin will recognize which value is nullable.

The generated classes compile only when the project has the annotations as a dependency. The Kotlin standard library
brings the JetBrains annotations; a project without it has to add them:

```kotlin
dependencies {
    implementation("org.jetbrains:annotations:26.1.0")
}
```

To use other annotations, name them:

```kotlin
avro {
    createNullSafeAnnotations = true
    nullSafeAnnotationNullable = "jakarta.annotation.Nullable"
    nullSafeAnnotationNotNull = "jakarta.annotation.Nonnull"
}
```

#### How do I use custom conversions, logical type factories or Velocity tools?
Name the classes in the `avro` extension and provide them through a dependency of the project, either another module
of the build or a JAR:

```kotlin
dependencies {
    implementation(project(":custom-conversions"))
}

avro {
    customConversions = listOf("com.example.TimeZoneConversion")
    customLogicalTypeFactories = listOf("com.example.TimeZoneLogicalTypeFactory")
    velocityToolsClassesNames = listOf("com.example.CommentGenerator")
}
```

The classes are loaded from the `runtimeClasspath` configuration (`testRuntimeClasspath` for the test schemas). They
cannot live in the same project as the schemas: its classes are compiled only after the code is generated.

The Java classes are generated with the Avro compiler that comes with the plugin, whichever Avro version the project
itself depends on.

#### I get my Avro schemas from a Maven dependency, how can I add JAR files that contain schemas?
Use `Configuration` to get a reference to the JAR files and add to `sourceZipFiles`: 

```kotlin
val avroSources: Configuration by configurations.creating

avroSources("some.group.id:dependency-containing-avro-sources-artifact-id:1.0.0")

avro {
    sourceZipFiles = avroSources.files.map { it.path }
} 
```

