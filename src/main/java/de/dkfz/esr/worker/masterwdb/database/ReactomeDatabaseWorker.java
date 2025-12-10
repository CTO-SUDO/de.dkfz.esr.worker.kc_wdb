package de.dkfz.esr.worker.masterwdb.database;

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

import static de.dkfz.esr.worker.masterwdb.jooq.reactome.Tables.NEWEST_EXPORT_WITH_DATA;
import static de.dkfz.esr.worker.masterwdb.jooq.reactome.tables.Overview.OVERVIEW;
import static de.dkfz.esr.worker.masterwdb.jooq.reactome.tables.Pathway2gene.PATHWAY2GENE;

import de.dkfz.esr.kc_dto.dump_data_overview.ReactomOverview;
import de.dkfz.esr.kc_dto.enums.KnowledgeBaseEnum;
import de.dkfz.esr.kc_dto.enums.WDBStateEnum;
import de.dkfz.esr.kc_dto.kdb.WDB_Gene;
import de.dkfz.esr.kc_dto.kdb.WDB_Pathway;
import de.dkfz.esr.kc_dto.kdb.WDB_PathwayDescription;
import de.dkfz.esr.kc_dto.utility.UUIDv5Generator;
import de.dkfz.esr.worker.masterwdb.config.Worker;
import de.dkfz.esr.worker.masterwdb.configUtil.ServerConfig;
import de.dkfz.esr.worker.masterwdb.jooq.reactome.tables.pojos.NewestExportWithData;
import de.dkfz.esr.worker.masterwdb.jooq.reactome.tables.pojos.Overview;
import de.dkfz.esr.worker.masterwdb.jooq.reactome.tables.pojos.Pathway2gene;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.apache.tomcat.jdbc.pool.DataSource;
import org.jooq.DSLContext;
import org.jooq.SQLDialect;
import org.jooq.impl.DSL;

/**
 * Created on 03.12.2019.
 */
public class ReactomeDatabaseWorker {

	private final DSLContext context;

	public ReactomeDatabaseWorker() {
		DataSource ds = ServerConfig.get().getReactomeDS();
		Worker config = ServerConfig.get().getConfig();
		this.context = DSL
				.using(ds, SQLDialect.valueOf(config.getDatabases().getReactome().getDialect()));
	}

	public List<WDB_Gene> getGenes() {
		List<WDB_Gene> genes = new ArrayList<>();

		List<String> reactomeGenes = context.selectDistinct(PATHWAY2GENE.GENE_NAME).from(PATHWAY2GENE)
				.fetch(PATHWAY2GENE.GENE_NAME);
		for (String gene : reactomeGenes) {
			List<Pathway2gene> reactomeView = context.selectFrom(PATHWAY2GENE)
					.where(PATHWAY2GENE.GENE_NAME.eq(gene)).fetchInto(Pathway2gene.class);
			List<WDB_Pathway> pathways = new ArrayList<>();
			for (Pathway2gene re : reactomeView) {
				List<WDB_PathwayDescription> descriptions = new ArrayList<>();
				String url = "https://reactome.org/content/detail/" + re.getPathwayId();
				UUID id = UUIDv5Generator.nameUUIDFromNamespaceAndString(UUIDv5Generator.NAMESPACE_OID,
						WDB_PathwayDescription.class + re.getPathwayId() + re.getPathwayName() + gene
								+ "PATHWAY2GENE" + url + KnowledgeBaseEnum.REACTOME);
				descriptions.add(new WDB_PathwayDescription(id, id, null, null,
						re.getPathwayName(), "Reactome ID: " + re.getPathwayId(), gene,
						url, KnowledgeBaseEnum.REACTOME.toString(), "System", "", WDBStateEnum.EXTERNAL,
						"Reactome", LocalDateTime.now(), "System", LocalDateTime.now(), null, false));
				pathways.add(new WDB_Pathway(re.getPathwayName(), descriptions));
			}
			genes.add(
					new WDB_Gene(gene, new ArrayList<>(), new ArrayList<>(), new ArrayList<>(), pathways));
		}
		return genes;
	}

	public ReactomOverview getReactomOverview() {
		NewestExportWithData newest =
				context.selectFrom(NEWEST_EXPORT_WITH_DATA)
						.fetchOneInto(NewestExportWithData.class);
		if (newest != null) {
			Overview overview = context.selectFrom(OVERVIEW)
					.where(OVERVIEW.EXPORT_ID.eq(newest.getExportId())).fetchOneInto(Overview.class);

			return new ReactomOverview(overview.getExportNumberOfGenes(),
					overview.getExportNumberOfPathways(), overview.getExportNumberOfAllEntries(),
					overview.getExportDate());
		} else {
			return new ReactomOverview(0, 0, 0, LocalDateTime.now());
		}
	}

}
