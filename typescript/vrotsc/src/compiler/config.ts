/*-
 * #%L
 * vrotsc
 * %%
 * Copyright (C) 2023 - 2024 VMware
 * %%
 * Build Tools for VMware Aria
 * Copyright 2023 VMware, Inc.
 *
 * This product is licensed to you under the BSD-2 license (the "License"). You may not use this product except in compliance with the BSD-2 License.
 *
 * This product may include a number of subcomponents with separate copyright notices and license terms. Your use of these subcomponents is subject to the terms and conditions of the subcomponent's license, as noted in the LICENSE file.
 * #L%
 */
import * as ts from "typescript";
import { system } from "../system/system";

/**
 * Function to create compiler options for TypeScript.
 * @param {string} rootDir - The root directory of the project.
 * @param {string} [projectPath] - The path to the tsconfig.json file.
 * @param {string} [target] - The target ECMAScript version.
 * @returns {ts.CompilerOptions} - The compiler options for TypeScript.
 */
export function createCompilerOptions(rootDir: string, projectPath?: string, target?: string): ts.CompilerOptions {
	if (projectPath) {
		const tsconfigText = system.readFile(projectPath).toString();
		const parsed = ts.parseConfigFileTextToJson(projectPath, tsconfigText);
		const parseHost = createParseConfigHost();
		const basePath = system.dirname(system.resolvePath(projectPath));
		const parsedCommandLine = ts.parseJsonConfigFileContent(parsed.config, parseHost, basePath);
		const options = parsedCommandLine.options;
		if (target) {
			options.target = getScriptTarget(target);
		}
		return options;
	}
	else {
		const modern = isModernTarget(target);
		return {
			module: ts.ModuleKind.ESNext,
			moduleResolution: ts.ModuleResolutionKind.NodeJs,
			target: getScriptTarget(target),
			lib: modern ? [
				"lib.es2015.d.ts",
				"lib.es2016.d.ts",
				"lib.es2017.d.ts",
				"lib.es2018.d.ts"
			] : [
				"lib.es5.d.ts",
				"lib.es2015.core.d.ts",
				"lib.es2015.collection.d.ts",
				"lib.es2015.iterable.d.ts",
				"lib.es2015.promise.d.ts",
				"lib.es2016.array.include.d.ts",
				"lib.es2017.string.d.ts",
				"lib.es2017.object.d.ts"
			],
			strict: false,
			allowUnreachableCode: true,
			stripInternal: false,
			removeComments: false,
			experimentalDecorators: true,
			emitDecoratorMetadata: true,
			importHelpers: true,
			suppressOutputPathCheck: true,
			rootDir: rootDir,
			baseUrl: rootDir,
			allowJs: true,
			declaration: true,
			sourceMap: true,
			declarationMap: false,
            ignoreDeprecations: "5.0"
		};
	}
}

/**
 * Function to create a ParseConfigHost.
 *
 * A ParseConfigHost provides methods that are used by the TypeScript compiler
 * to interact with the host environment, such as reading files or checking if
 * a file exists. This is particularly useful when dealing with tsconfig.json
 * files, as it allows the compiler to read and understand the configuration
 * settings.
 *
 * For us, we use it to read the tsconfig.json file and parse it into a
 * ts.CompilerOptions object. Required by the TypeScript compiler
 *
 * @returns {ts.ParseConfigHost} - The host for parsing the config.
 */
function createParseConfigHost(): ts.ParseConfigHost {
	return {
		useCaseSensitiveFileNames: false,
		fileExists: (fileName: string): boolean => {
			return system.fileExists(fileName);
		},
		readFile: (path: string): string => {
			return system.readFile(path).toString();
		},
		readDirectory: (path: string, extensions: string[], excludes: string[], includes: string[], depth: number): string[] => {
			return system.getFiles(path, false);
		}
	};
}

/**
 * Check if the target is a modern ECMAScript version.
 * @param {string} [target] - The target ECMAScript version.
 * @returns {boolean} - True if the target is modern, false otherwise.
 */
export function isModernTarget(target?: string): boolean {
	const normalized = (target || "").trim().toLowerCase();
	return normalized === "rhino1.8"
		|| normalized === "rhino1.9"
		|| normalized === "es2015"
		|| normalized === "es2016"
		|| normalized === "es2017"
		|| normalized === "es2018"
		|| normalized === "es2019"
		|| normalized === "es2020"
		|| normalized === "es2021"
		|| normalized === "es2022"
		|| normalized === "es2023"
		|| normalized === "esnext";
}

/**
 * Get the TypeScript ScriptTarget enum value for a given target string.
 * @param {string} [target] - The target ECMAScript version.
 * @returns {ts.ScriptTarget} - The corresponding ScriptTarget value.
 */
export function getScriptTarget(target?: string): ts.ScriptTarget {
	const normalized = (target || "").trim().toLowerCase();
	switch (normalized) {
		case "es2015":
		case "rhino1.8":
			return ts.ScriptTarget.ES2015;
		case "es2016":
			return ts.ScriptTarget.ES2016;
		case "es2017":
			return ts.ScriptTarget.ES2017;
		case "es2018":
			return ts.ScriptTarget.ES2018;
		case "es2019":
			return ts.ScriptTarget.ES2019;
		case "es2020":
			return ts.ScriptTarget.ES2020;
		case "es2021":
			return ts.ScriptTarget.ES2021;
		case "es2022":
			return ts.ScriptTarget.ES2022;
		case "es2023":
			return ts.ScriptTarget.ES2023;
		case "esnext":
		case "rhino1.9":
			return ts.ScriptTarget.ESNext;
		default:
			return ts.ScriptTarget.ES5;
	}
}