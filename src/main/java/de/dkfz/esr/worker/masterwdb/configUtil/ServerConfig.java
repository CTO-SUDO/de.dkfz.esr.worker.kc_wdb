package de.dkfz.esr.worker.masterwdb.configUtil;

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

import de.dkfz.esr.transmissionlibrary.config.Database;
import de.dkfz.esr.transmissionlibrary.config.Proxy;
import de.dkfz.esr.transmissionlibrary.utility.JSON_Reader;
import de.dkfz.esr.transmissionlibrary.utility.OS_Identifier;
import de.dkfz.esr.worker.masterwdb.config.Worker;
import java.io.IOException;
import java.nio.file.FileSystems;
import org.apache.tomcat.jdbc.pool.DataSource;

/**
 * Class initializes JaxB config classes and data sources
 **/
public class ServerConfig {


	private static final String FILE_SERVERCONFIG = "config.json";
	private static final String FILE_PROXY = "proxy.json";

	private static final ServerConfig instance = new ServerConfig();
	protected Proxy proxy = new Proxy();
	private String fallback;
	private String projectName;

	private Worker worker;

	private DataSource ownDS;
	private DataSource ensemblDS;
	private DataSource reactomeDS;
	private DataSource oncoKBDS;
	private DataSource civicDS;
	private DataSource jaxDS;
	private DataSource customDS;

	private ServerConfig() {
		worker = new Worker();
	}

	public static ServerConfig get() {
		return instance;
	}

	/**
	 * Initialize the class by searching for the configuration files in folder with project name in
	 * main directory or in fallback path
	 *
	 * @param projectName name of the project/ Webcontext
	 */
	public static void initialize(String projectName) throws IOException {
		instance.projectName = projectName;
		instance.fallback =
				OS_Identifier.get().getDefaultFilePath() + FileSystems.getDefault().getSeparator()
						+ "KC_WDB" + FileSystems.getDefault().getSeparator();

		instance.worker = JSON_Reader.get()
				.readJson(FILE_SERVERCONFIG, Worker.class, instance.projectName, instance.fallback);
		instance.proxy = JSON_Reader.get()
				.readJson(FILE_PROXY, Proxy.class, instance.projectName, instance.fallback);
	}

	public Worker getConfig() {
		return worker;
	}

	/**
	 * @return Data source for the own database
	 */
	public DataSource getOwnDS() {

		if (worker.getDatabases().getOwnDataBase() != null && ownDS == null) {
			Database config = worker.getDatabases().getOwnDataBase();
			String url = config.getDriver() + config.getHost() + "/" + config.getDatabase();
			ownDS = getDataSource(url, config.getUser(), config.getPassword(), config.getDrivername()
			);
		}
		return ownDS;
	}

	/**
	 * @return Data source for the Ensembl database
	 */
	public DataSource getEnsemblDS() {
		if (worker.getDatabases().getEnsembl() != null && ensemblDS == null) {
			Database config = worker.getDatabases().getEnsembl();
			String url = config.getDriver() + config.getHost() + "/" + config.getDatabase();
			ensemblDS = getDataSource(url, config.getUser(), config.getPassword(), config.getDrivername()
			);
		}
		return ensemblDS;
	}

	/**
	 * @return Data source for the OncoKB database
	 */
	public DataSource getOncoKBDS() {
		if (worker.getDatabases().getOncoKB() != null && oncoKBDS == null) {
			Database config = worker.getDatabases().getOncoKB();
			String url = config.getDriver() + config.getHost() + "/" + config.getDatabase();
			oncoKBDS = getDataSource(url, config.getUser(), config.getPassword(), config.getDrivername()
			);
		}
		return oncoKBDS;
	}

	/**
	 * @return Data source for the Reactome database
	 */
	public DataSource getReactomeDS() {
		if (worker.getDatabases().getReactome() != null && reactomeDS == null) {
			Database config = worker.getDatabases().getReactome();
			String url = config.getDriver() + config.getHost() + "/" + config.getDatabase();
			reactomeDS = getDataSource(url, config.getUser(), config.getPassword(),
					config.getDrivername());
		}
		return reactomeDS;
	}

	/**
	 * @return Data source for the CIViC database
	 */
	public DataSource getCivicDS() {
		if (worker.getDatabases().getCivic() != null && civicDS == null) {
			Database config = worker.getDatabases().getCivic();
			String url = config.getDriver() + config.getHost() + "/" + config.getDatabase();
			civicDS = getDataSource(url, config.getUser(), config.getPassword(), config.getDrivername()
			);
		}
		return civicDS;
	}

	/**
	 * @return Data source for the CKB-JAX database
	 */
	public DataSource getJAXDS() {
		if (worker.getDatabases().getJax() != null && jaxDS == null) {
			Database config = worker.getDatabases().getJax();
			String url = config.getDriver() + config.getHost() + "/" + config.getDatabase();
			jaxDS = getDataSource(url, config.getUser(), config.getPassword(),
					config.getDrivername());
		}
		return jaxDS;
	}

	/**
	 * @return Data source for the custom database
	 */
	public DataSource getCustomDS() {
		if (worker.getDatabases().getCustom() != null && customDS == null) {
			Database config = worker.getDatabases().getCustom();
			String url = config.getDriver() + config.getHost() + "/" + config.getDatabase();
			customDS = getDataSource(url, config.getUser(), config.getPassword(),
					config.getDrivername());
		}
		return customDS;
	}

	public Proxy getProxy() {
		return proxy;
	}

	protected DataSource getDataSource(String url, String user, String password, String treiber) {
		DataSource dataSource = new DataSource();
		dataSource.setDriverClassName(treiber);
		dataSource.setUsername(user);
		dataSource.setPassword(password);
		dataSource.setUrl(url);
		dataSource.setInitialSize(1);
		dataSource.setMaxActive(20);
		dataSource.setMaxIdle(10);
		dataSource.setMinIdle(0);
		dataSource.setTestOnBorrow(true);
		dataSource.setDefaultAutoCommit(true);
		return dataSource;
	}
}
