/*
* Licensed to the Apache Software Foundation (ASF) under one
* or more contributor license agreements.  See the NOTICE file
* distributed with this work for additional information
* regarding copyright ownership.  The ASF licenses this file
* to you under the Apache License, Version 2.0 (the
* "License"); you may not use this file except in compliance
* with the License.  You may obtain a copy of the License at
*
*     https://www.apache.org/licenses/LICENSE-2.0
*
* Unless required by applicable law or agreed to in writing, software
* distributed under the License is distributed on an "AS IS" BASIS,
* WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
* See the License for the specific language governing permissions and
* limitations under the License.
*/
package eu.eventloopsoftware.avro.gradle.plugin

import java.nio.file.Path
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream
import kotlin.io.path.*
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import org.gradle.testkit.runner.BuildResult
import org.gradle.testkit.runner.GradleRunner
import org.gradle.testkit.runner.TaskOutcome
import org.junit.jupiter.api.io.TempDir

/**
 * Schema and protocol files that come from a zip file, which is how a project reads the ones another artifact
 * publishes. The inclusion and exclusion patterns select files of a zip file as they select files of the source
 * directory.
 */
class SourceZipFilesTest {

  @TempDir lateinit var projectDir: Path

  @Test
  fun `schema and protocol in a zip file are generated`() {
    // given
    writeProject()
    writeZip("Kept.avsc" to schema("Kept"), "Calls.avpr" to protocol("Calls", "CallFailed"))

    // when
    val result = generate()

    // then
    assertEquals(TaskOutcome.SUCCESS, result.task(":avroGenerateJavaClasses")?.outcome)
    assertTrue(generatedFile("Kept.java").exists())
    assertTrue(generatedFile("CallFailed.java").exists())
  }

  @Test
  fun `schema excluded by a pattern is not generated from a zip file`() {
    // given
    writeProject("""excludedSchemaFiles = setOf("**/Skipped.avsc")""")
    writeZip("Kept.avsc" to schema("Kept"), "Skipped.avsc" to schema("Skipped"))

    // when
    val result = generate()

    // then
    assertEquals(TaskOutcome.SUCCESS, result.task(":avroGenerateJavaClasses")?.outcome)
    assertTrue(generatedFile("Kept.java").exists())
    assertFalse(generatedFile("Skipped.java").exists())
  }

  @Test
  fun `protocol excluded by a pattern is not generated from a zip file`() {
    // given
    writeProject("""excludedProtocolFiles = setOf("**/Skipped.avpr")""")
    writeZip(
        "Calls.avpr" to protocol("Calls", "CallFailed"),
        "Skipped.avpr" to protocol("Skipped", "SkippedFailed"),
    )

    // when
    val result = generate()

    // then
    assertEquals(TaskOutcome.SUCCESS, result.task(":avroGenerateJavaClasses")?.outcome)
    assertTrue(generatedFile("CallFailed.java").exists())
    assertFalse(generatedFile("SkippedFailed.java").exists())
  }

  private fun writeProject(option: String = "") {
    projectDir.resolve("settings.gradle.kts").writeText("")
    projectDir
        .resolve("build.gradle.kts")
        .writeText(
            """
            plugins {
                id("eu.eventloopsoftware.avro-gradle-plugin")
            }

            avro {
                sourceZipFiles = listOf("$ZIP_FILE")
                $option
            }
            """
                .trimIndent()
        )
  }

  private fun writeZip(vararg entries: Pair<String, String>) {
    ZipOutputStream(projectDir.resolve(ZIP_FILE).outputStream()).use { zip ->
      entries.forEach { (name, content) ->
        zip.putNextEntry(ZipEntry(name))
        zip.write(content.toByteArray())
        zip.closeEntry()
      }
    }
  }

  private fun schema(name: String): String =
      """
      {
        "namespace": "example.avro",
        "type": "record",
        "name": "$name",
        "fields": [
          {
            "name": "id",
            "type": "string"
          }
        ]
      }
      """
          .trimIndent()

  private fun protocol(name: String, errorName: String): String =
      """
      {
        "namespace": "example.avro",
        "protocol": "$name",
        "types": [
          {
            "type": "error",
            "name": "$errorName",
            "fields": [
              {
                "name": "reason",
                "type": "string"
              }
            ]
          }
        ],
        "messages": {}
      }
      """
          .trimIndent()

  private fun generate(): BuildResult =
      GradleRunner.create()
          .withProjectDir(projectDir.toFile())
          .withArguments("avroGenerateJavaClasses", "--stacktrace")
          .withPluginClasspath()
          .forwardOutput()
          .build()

  private fun generatedFile(name: String): Path =
      projectDir.resolve("build/generated-sources-avro/example/avro").resolve(name)

  private companion object {
    const val ZIP_FILE = "schemas.zip"
  }
}
