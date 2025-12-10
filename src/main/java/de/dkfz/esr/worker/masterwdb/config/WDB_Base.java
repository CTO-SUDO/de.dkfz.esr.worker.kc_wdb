package de.dkfz.esr.worker.masterwdb.config;

import de.dkfz.esr.transmissionlibrary.config.Base;
import java.util.List;

public class WDB_Base extends Base {

	private List<String> used_sources;
	private String createSynchronizeCron;

	public WDB_Base() {
		super();
	}

	public WDB_Base(String name, String apiKey, List<String> authorized_apiKeys,
			Boolean keycloak, List<String> used_sources, String createSynchronizeCron) {
		super(name, apiKey, authorized_apiKeys, keycloak, false);
		this.used_sources = used_sources;
		this.createSynchronizeCron = createSynchronizeCron;
	}

	public List<String> getUsed_sources() {
		return used_sources;
	}

	public void setUsed_sources(List<String> used_sources) {
		this.used_sources = used_sources;
	}

	public String getCreateSynchronizeCron() {
		return createSynchronizeCron;
	}

	public void setCreateSynchronizeCron(String createSynchronizeCron) {
		this.createSynchronizeCron = createSynchronizeCron;
	}
}
