package de.dkfz.esr.worker.masterwdb.worker;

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

import static de.dkfz.esr.worker.masterwdb.jooq.mateo_db.tables.BockbaseLog.BOCKBASE_LOG;

import de.dkfz.esr.worker.masterwdb.config.Worker;
import de.dkfz.esr.worker.masterwdb.configUtil.ServerConfig;
import java.time.LocalDateTime;
import org.apache.tomcat.jdbc.pool.DataSource;
import org.jooq.DSLContext;
import org.jooq.SQLDialect;
import org.jooq.impl.DSL;

public class LoggerService {

	private final DSLContext context;

	public LoggerService() {
		DataSource ds = ServerConfig.get().getOwnDS();
		Worker config = ServerConfig.get().getConfig();
		this.context = DSL.using(ds,
				SQLDialect.valueOf(config.getDatabases().getOwnDataBase().getDialect()));
	}

	public void saveLog(String message, String error) {
		context.insertInto(BOCKBASE_LOG)
				.columns(BOCKBASE_LOG.TEXT, BOCKBASE_LOG.EXCEPTION, BOCKBASE_LOG.TIMESTAMP)
				.values(message, error,
						LocalDateTime.now()).execute();
	}
}
