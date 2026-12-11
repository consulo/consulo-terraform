/*
 * Copyright 2013-2026 consulo.io
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 * http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

import org.jspecify.annotations.NullMarked;

@NullMarked
module consulo.terraform.impl {
    requires java.desktop;
    requires com.google.gson;
    requires consulo.application.api;
    requires consulo.application.content.api;
    requires consulo.base.icon.library;
    requires consulo.base.localize.library;
    requires consulo.code.editor.api;
    requires consulo.color.scheme.api;
    requires consulo.component.api;
    requires consulo.configurable.api;
    requires consulo.datacontext.api;
    requires consulo.disposer.api;
    requires consulo.document.api;
    requires consulo.execution.api;
    requires consulo.file.chooser.api;
    requires consulo.file.editor.api;
    requires consulo.file.template.api;
    requires consulo.find.api;
    requires consulo.ide.api;
    requires consulo.index.io;
    requires consulo.language.api;
    requires consulo.language.impl;
    requires consulo.language.editor.api;
    requires consulo.language.editor.impl;
    requires consulo.language.editor.refactoring.api;
    requires consulo.language.editor.ui.api;
    requires consulo.language.code.style.api;
    requires consulo.language.code.style.ui.api;
    requires consulo.language.spellchecker.api;
    requires consulo.language.copyright.api;
    requires consulo.localize.api;
    requires consulo.logging.api;
    requires consulo.module.api;
    requires consulo.module.content.api;
    requires consulo.navigation.api;
    requires consulo.navigation.bar.api;
    requires consulo.path.macro.api;
    requires consulo.platform.api;
    requires consulo.process.api;
    requires consulo.project.api;
    requires consulo.project.ui.api;
    requires consulo.project.ui.view.api;
    requires consulo.ui.api;
    requires consulo.ui.ex.api;
    requires consulo.ui.ex.awt.api;
    requires consulo.usage.api;
    requires consulo.util.collection;
    requires consulo.util.dataholder;
    requires consulo.util.lang;
    requires consulo.util.io;
    requires consulo.util.concurrent;
    requires consulo.util.xml.serializer;
    requires consulo.version.control.system.api;
    requires consulo.virtual.file.system.api;
    requires consulo.undo.redo.api;
    requires consulo.language.inject.advanced.api;

    exports com.intellij.terraform.copyright;
    exports com.intellij.terraform.template;
    exports com.intellij.terraform.template.editor;
    exports com.intellij.terraform.template.lexer;
    exports com.intellij.terraform.template.model;
    exports com.intellij.terraform.template.psi;
    exports consulo.terraform.icon;
    exports consulo.terraform.localize;
    exports org.intellij.terraform;
    exports org.intellij.terraform.config;
    exports org.intellij.terraform.config.actions;
    exports org.intellij.terraform.config.codeinsight;
    exports org.intellij.terraform.config.documentation;
    exports org.intellij.terraform.config.documentation.psi;
    exports org.intellij.terraform.config.editor;
    exports org.intellij.terraform.config.findUsages;
    exports org.intellij.terraform.config.formatter;
    exports org.intellij.terraform.config.hints;
    exports org.intellij.terraform.config.inspection;
    exports org.intellij.terraform.config.model;
    exports org.intellij.terraform.config.model.loader;
    exports org.intellij.terraform.config.model.local;
    exports org.intellij.terraform.config.model.version;
    exports org.intellij.terraform.config.patterns;
    exports org.intellij.terraform.config.psi;
    exports org.intellij.terraform.config.refactoring;
    exports org.intellij.terraform.config.spellchecker;
    exports org.intellij.terraform.config.util;
    exports org.intellij.terraform.hcl;
    exports org.intellij.terraform.hcl.codeinsight;
    exports org.intellij.terraform.hcl.codeinsight.hint;
    exports org.intellij.terraform.hcl.editor;
    exports org.intellij.terraform.hcl.findUsages;
    exports org.intellij.terraform.hcl.formatter;
    exports org.intellij.terraform.hcl.navigation;
    exports org.intellij.terraform.hcl.patterns;
    exports org.intellij.terraform.hcl.psi;
    exports org.intellij.terraform.hcl.psi.common;
    exports org.intellij.terraform.hcl.psi.impl;
    exports org.intellij.terraform.hcl.psi.reference;
    exports org.intellij.terraform.hcl.refactoring;
    exports org.intellij.terraform.hcl.search;
    exports org.intellij.terraform.hcl.spellchecker;
    exports org.intellij.terraform.hcl.structureView;
    exports org.intellij.terraform.hil;
    exports org.intellij.terraform.hil.codeinsight;
    exports org.intellij.terraform.hil.findUsages;
    exports org.intellij.terraform.hil.formatter;
    exports org.intellij.terraform.hil.inspection;
    exports org.intellij.terraform.hil.patterns;
    exports org.intellij.terraform.hil.psi;
    exports org.intellij.terraform.hil.psi.impl;
    exports org.intellij.terraform.hil.psi.template;
    exports org.intellij.terraform.hil.refactoring;
    exports org.intellij.terraform.install;
    exports org.intellij.terraform.macros;
    exports org.intellij.terraform.opentofu;
    exports org.intellij.terraform.opentofu.codeinsight;
    exports org.intellij.terraform.opentofu.inspection;
    exports org.intellij.terraform.opentofu.model;
    exports org.intellij.terraform.opentofu.patterns;
    exports org.intellij.terraform.opentofu.runtime;
    exports org.intellij.terraform.runtime;
    exports org.intellij.terraform.stack.component;
    exports org.intellij.terraform.stack.deployment;
    exports org.intellij.terraform.terragrunt;
    exports org.intellij.terraform.terragrunt.codeinsight;
    exports org.intellij.terraform.terragrunt.inspection;
    exports org.intellij.terraform.terragrunt.model;
    exports org.intellij.terraform.terragrunt.patterns;
    exports org.intellij.terraform.terragrunt.runtime;
    exports org.intellij.terraform.test;
    exports org.intellij.terraform.test.codeinsight;
    exports org.intellij.terraform.test.model;
    exports org.intellij.terraform.test.patterns;

    opens com.intellij.terraform.template to consulo.util.xml.serializer, consulo.component.impl;
    opens org.intellij.terraform.config.model to consulo.util.xml.serializer, consulo.component.impl;
    opens org.intellij.terraform.config.model.local to consulo.util.xml.serializer, consulo.component.impl;
    opens org.intellij.terraform.opentofu.runtime to consulo.util.xml.serializer, consulo.component.impl;
    opens org.intellij.terraform.runtime to consulo.util.xml.serializer, consulo.component.impl;
    opens org.intellij.terraform.terragrunt.runtime to consulo.util.xml.serializer, consulo.component.impl;
}
