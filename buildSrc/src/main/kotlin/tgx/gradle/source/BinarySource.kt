package tgx.gradle.source

import org.gradle.api.file.DirectoryProperty
import org.gradle.api.provider.Property
import org.gradle.api.provider.ValueSource
import org.gradle.api.provider.ValueSourceParameters
import tgx.gradle.task.findBinary
import tgx.gradle.task.resolveBinary

abstract class BinarySource : ValueSource<String, BinarySource.Params> {
  interface Params : ValueSourceParameters {
    val name: Property<String>
    val msys2Dir: DirectoryProperty
    val required: Property<Boolean>
  }

  override fun obtain(): String? {
    // A source of values, so that the configuration cache depends on the path found, not on PATH
    val name = parameters.name.get()
    return if (parameters.required.get()) {
      resolveBinary(name, parameters.msys2Dir)
    } else {
      findBinary(name, parameters.msys2Dir)
    }
  }
}
