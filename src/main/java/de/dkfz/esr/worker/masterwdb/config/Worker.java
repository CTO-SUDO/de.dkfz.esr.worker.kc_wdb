package de.dkfz.esr.worker.masterwdb.config;

import de.dkfz.esr.json_library.GsonClass;
import de.dkfz.esr.transmissionlibrary.config.EMailService;

public class Worker extends GsonClass {

	private WDB_Base base;
	private Databases databases;
	private EMailService eMailService;

	public Worker() {
	}

	public Worker(WDB_Base base, Databases databases, EMailService eMailService) {
		this.base = base;
		this.databases = databases;
		this.eMailService = eMailService;
	}

	public WDB_Base getBase() {
		return base;
	}

	public void setBase(WDB_Base base) {
		this.base = base;
	}

	public Databases getDatabases() {
		return databases;
	}

	public void setDatabases(Databases databases) {
		this.databases = databases;
	}

	public EMailService geteMailService() {
		return eMailService;
	}

	public void seteMailService(EMailService eMailService) {
		this.eMailService = eMailService;
	}
}
