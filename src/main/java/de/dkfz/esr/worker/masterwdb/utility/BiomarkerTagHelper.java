package de.dkfz.esr.worker.masterwdb.utility;

/*-
 * #%L
 * KC WDB Worker
 * %%
 * Copyright (C) 2022 Deutsches Krebsforschungszentrum and other contributors, https://www.dkfz.de/
 * %%
 * SPDX-FileCopyrightText: 2022 Deutsches Krebsforschungszentrum and other contributors, https://www.dkfz.de/
 * SPDX-License-Identifier: MIT License
 *
 * For more Details see LICENSE.txt
 * #L%
 */

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

public class BiomarkerTagHelper {

	private final static String DNA_PATTERN_REGEX =
			"(.*3''.*)|"
					+ "(.*5''.*)|"
					+ "(.*alteration.*)|"
					+ "(.*alternative transcript.*)|"
					+ "(.*c-terminal.*)|"
					+ "(.*cytoplasmic expression.*)|"
					+ "(.*cytoplasmic mislocation.*)|"
					+ "(.*deletion.*)|"
					+ "(.*domain.*)|"
					+ "(.*exon.*)|"
					+ "(.*gain.*)|"
					+ "(.*gof.*)|"
					+ "(.*heterozygosity.*)|"
					+ "(.*homozygosity.*)|"
					+ "(.*\\smut.*)|"
					+ "(.*inactivation.*)|"
					+ "(.*insertion.*)|"
					+ "(.*internal duplication.*)|"
					+ "(.*internal tandem duplication.*)|"
					+ "(.*intron.*)|"
					+ "(.*loss.*)|"
					+ "(.*loh.*)|"
					+ "(.*lof.*)|"
					+ "(.*methylation.*)|"
					+ "(.*microsatellite.*)|"
					+ "(.*mutant.*)|"
					+ "(.*mutation.*)|"
					+ "(.*n-terminal.*)|"
					+ "(.*nuclear expression.*)|"
					+ "(.*nuclear translocation.*)|"
					+ "(.*phosphorylation.*)|"
					+ "(.*earrange.*)|"
					+ "(.*rearrangement.*)|"
					+ "(.*serum level.*)|"
					+ "(.*unknown.*)|"
					+ "(vv*i*)|"
					+ "(.*ugt2b15.*)|"
					+ "(.*wild\\s*type.*)|"
					+ "([e]{1}[x]{1}\\d+.*)|"
					+ "(c\\.-?\\d+\\*?)|"
					+ "(del)|"
					+ "(arv567es)|"
					+ "(cd44v6)|"
					+ "(.*cyp.*)|"
					+ "(.*mislocalization.*)|"
					+ "(dnmt3b7)|"
					+ "(double ph)|"
					+ "(.*deficiency.*)|"
					+ "(.*metabolizer.*)|"
					+ "(epigenetic silencing)|"
					+ "(.*g6pd.*)|"
					+ "(.*gstm1.*)|"
					+ "(gstt1.*)|"
					+ "(.*hla-.*)|"
					+ "(itd.*)|"
					+ "(.*nat.*)|"
					+ "(.*nudt15.*)|"
					+ "(.*activity.*)|"
					+ "(.*slc6a4.*)|"
					+ "(.*slco1b.*)|"
					+ "(.*snp309.*)|"
					+ "(.*tgfbr1.*)|"
					+ "(.*tpmt.*)|"
					+ "(.*splice.*)|"
					+ "(.*ugt1.*)|"
					+ "(casp8l)|"
					+ "(.*class.*)|"
					+ "(.*trunc.*)|";

	private final static String VARIANT_PATTERN_REGEX =
			"(((p\\.)|^|\\s|\\()[VADEGFLSYCWPHQRIMTNK]\\d+[VADEGFLSYCWPHQRIMTNKX\\*]?((del\\w*)|(fs(\\*\\d*)?)|(ins\\w*)|(dup\\w*))?($|\\s|\\)))|(^[Rr][Ss]\\d+$)|(((c\\.)|^|\\s|\\()[TAGC]\\d+([TAGC]|(\\*)|(del\\w*)|(fs(\\*\\d*)?)|(ins\\w*)|(dup\\w*))?($|\\s|\\)))|(((c\\.)|^|\\s|\\()(\\d+[+-]?)?\\d+[TAGC]>([TAGC]|(\\*))((del\\w*)|(fs(\\*\\d*)?)|(ins\\w*)|(dup\\w*))?($|\\s|\\)))|(((p\\.)|^|\\s|\\()[VADEGFLSYCWPHQRIMTNK]\\d+_[VADEGFLSYCWPHQRIMTNK]\\d+?((delins\\w*)(del\\w*)|(ins\\w*)|(dup\\w*))?[VADEGFLSYCWPHQRIMTNK]*($|\\s|\\)))|(((p\\.)|^|\\s|\\()((Val)|(Ala)|(Asp)|(Glu)|(Gly)|(Phe)|(Leu)|(Ser)|(Tyr)|(Cys)|(Trp)|(Pro)|(His)|(Gln)|(Arg)|(Ile)|(Met)|(Thr)|(Asn)|(Lys))\\d+((Val)|(Ala)|(Asp)|(Glu)|(Gly)|(Phe)|(Leu)|(Ser)|(Tyr)|(Cys)|(Trp)|(Pro)|(His)|(Gln)|(Arg)|(Ile)|(Met)|(Thr)|(Asn)|(Lys)|\\*)?((del\\w*)|(fs(\\*\\d*)?)|(ins\\w*)|(dup\\w*))?($|\\s|\\)))";

	private final static String RNA_PATTERN_REGEX = "(.*expression.*)|"
			+ "(.*\\sexp)|"
			+ "(.*loss.*)|"
			+ "(.*positive.*)|"
			+ "(.*negative.*)|"
			+ "(.*low.*)|"
			+ "(.*high.*)|"
			+ "(.*transcript.*)|"
			+ "(.*rearrange.*)|"
			+ "(.*serum level.*)";

	private static boolean checkIfDNAPatternMatches(String alteration) {
		Pattern mypattern = Pattern.compile(DNA_PATTERN_REGEX, Pattern.CASE_INSENSITIVE);
		Matcher mymatcher = mypattern.matcher(alteration);
		return mymatcher.matches();
	}

	private static boolean checkIfVariantPatternMatches(String alteration) {
		Pattern mypattern = Pattern.compile(VARIANT_PATTERN_REGEX, Pattern.CASE_INSENSITIVE);
		Matcher mymatcher = mypattern.matcher(alteration);
		return mymatcher.matches();
	}

	private static boolean checkIfAlterationIsVariant(String alteration) {
		return checkIfDNAPatternMatches(alteration) || checkIfVariantPatternMatches(alteration) ||
				!alteration.toLowerCase().matches(
						"(amplification)|(copy\\s*number\\s*variation)|(expression)|((truncating\\s)?fusions?)");
	}

	private static boolean checkIfAlterationIsSV(String alteration) {
		return checkIfDNAPatternMatches(alteration) || alteration.toLowerCase()
				.matches("(.*amp.*)|(copy\\s*number\\s*variation)|(.*fusion.*)|(.*-.*)");
	}

	private static boolean checkIfAlterationIsRNA(String alteration) {
		return alteration.toLowerCase().matches(RNA_PATTERN_REGEX) && !alteration.toLowerCase()
				.matches("(.*activity.*)|(.*slow.*)|(.*microsatellit.*)");
	}

	private static boolean checkIfAlterationIsCNV(String alteration) {
		return alteration.toLowerCase().matches(DNA_PATTERN_REGEX) ||
				alteration.toLowerCase().matches("(.*amp.*)|(.*copy.*number.*variation.*)");
	}

	private static boolean checkIfAlterationIsFusion(String alteration) {
		return alteration.toLowerCase().matches(DNA_PATTERN_REGEX) ||
				alteration.toLowerCase().matches("(.*fusion.*)|(.*-.*)");
	}

	private static boolean checkIfAlterationIsMSISensor(String alteration) {
		return alteration.toLowerCase().matches("(msi)|(msisensor)");
	}

	private static boolean checkIfAlterationIsTMB(String alteration) {
		return alteration.toLowerCase().matches("(tmb)");
	}

	public static List<String> getTagsForAlteration(String alteration) {
		List<String> tags = new ArrayList<>();
		if (checkIfAlterationIsVariant(alteration)) {
			tags.add("SNV");
			tags.add("Indel");
			tags.add("Indel Germline");
			tags.add("SNV Germline");
			tags.add("MNV");
			tags.add("gSmVs");
		}
		if (checkIfAlterationIsSV(alteration)) {
			tags.add("SV");
		}
		if (checkIfAlterationIsRNA(alteration)) {
			tags.add("RNA");
		}
		if (checkIfAlterationIsCNV(alteration)) {
			tags.add("CNV");
		}
		if (checkIfAlterationIsFusion(alteration)) {
			tags.add("Fusion");
		}
		if (checkIfAlterationIsMSISensor(alteration)) {
			tags.add("MSIsensor");
		}
		if (checkIfAlterationIsTMB(alteration)) {
			tags.add("TMB");
		}
		return tags;
	}

	private static boolean checkIfTypeIsSiganture(String type) {
		return type.toLowerCase().matches("(a[cur]?\\d+.*)");
	}

	public static List<String> getTagsForDescriptionType(String type) {
		List<String> tags = new ArrayList<>();
		if (checkIfTypeIsSiganture(type) || type.toLowerCase().startsWith("mutational signature")) {
			tags.add("Mutational Signature");
		}
		if (type.toLowerCase().startsWith("tai") || type.toLowerCase().startsWith("hrd")
				|| type.toLowerCase().startsWith("lst")) {
			tags.add("HRD/LST/TAI");
		}
		if (type.toLowerCase().startsWith("mutational load") || type.toLowerCase().startsWith("tmb")) {
			tags.add("TMB");
		}
		if (type.toLowerCase().startsWith("msi")) {
			tags.add("MSIsensor");
		}
		if (type.toLowerCase().startsWith("purity")) {
			tags.add("Purity");
		}
		if (type.toLowerCase().startsWith("entity")) {
			tags.add("Entity");
		}
		if (type.toLowerCase().startsWith("topart")) {
			tags.add("TopArt");
		}
		if (type.toLowerCase().startsWith("cnv plot")) {
			tags.add("CNV Plot");
		}
		if (type.toLowerCase().startsWith("telomerecontent") || type.toLowerCase()
				.startsWith("altscore")) {
			tags.add("ALT-Score/Telomere-Content");
		}
		if (type.toLowerCase().startsWith("basket")) {
			tags.add("Baskets");
		}
		if (type.toLowerCase().startsWith("ploidy")) {
			tags.add("Ploidy");
		}
		if (type.toLowerCase().startsWith("transcript")) {
			tags.add("SNV");
			tags.add("Indel");
			tags.add("Indel Germline");
			tags.add("SNV Germline");
			tags.add("MNV");
			tags.add("gSmVs");
		}
		if (type.toLowerCase().startsWith("diagnostic") || type.toLowerCase().contains("gene") ||
				type.toLowerCase().startsWith("prognostic")) {
			tags.add("SNV");
			tags.add("Indel");
			tags.add("Indel Germline");
			tags.add("SNV Germline");
			tags.add("MNV");
			tags.add("gSmVs");
			tags.add("SV");
			tags.add("Fusion");
			tags.add("RNA");
			tags.add("CNV");
		}
		if (type.equals("Cancer Gene Consensus") || type.equals("HGNC Symbols") ||
				type.equals("Gene Name")) {
			tags.add("SNV");
			tags.add("Indel");
			tags.add("Indel Germline");
			tags.add("SNV Germline");
			tags.add("MNV");
			tags.add("gSmVs");
			tags.add("SV");
			tags.add("Fusion");
			tags.add("RNA");
			tags.add("CNV");
		}

		return tags.stream().distinct().collect(Collectors.toList());
	}
}
