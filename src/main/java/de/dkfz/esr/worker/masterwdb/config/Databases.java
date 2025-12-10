package de.dkfz.esr.worker.masterwdb.config;

import de.dkfz.esr.json_library.GsonClass;
import de.dkfz.esr.transmissionlibrary.config.Database;

public class Databases extends GsonClass {

	private Database ownDataBase;
	private Database ensembl;
	private Database oncoKB;
	private Database reactome;
	private Database civic;
	private Database jax;
	private Database custom;

	public Database getOwnDataBase() {
		return ownDataBase;
	}

	public void setOwnDataBase(Database ownDataBase) {
		this.ownDataBase = ownDataBase;
	}

	public Database getEnsembl() {
		return ensembl;
	}

	public void setEnsembl(Database ensembl) {
		this.ensembl = ensembl;
	}

	public Database getOncoKB() {
		return oncoKB;
	}

	public void setOncoKB(Database oncoKB) {
		this.oncoKB = oncoKB;
	}

	public Database getReactome() {
		return reactome;
	}

	public void setReactome(Database reactome) {
		this.reactome = reactome;
	}

	public Database getCivic() {
		return civic;
	}

	public void setCivic(Database civic) {
		this.civic = civic;
	}

	public Database getJax() {
		return jax;
	}

	public void setJax(Database jax) {
		this.jax = jax;
	}

	public Database getCustom() {
		return custom;
	}

	public void setCustom(Database custom) {
		this.custom = custom;
	}

	public Databases() {
	}

	public Databases(Database ownDataBase, Database ensembl, Database oncoKB, Database reactome,
			Database civic, Database jax, Database custom) {
		this.ownDataBase = ownDataBase;
		this.ensembl = ensembl;
		this.oncoKB = oncoKB;
		this.reactome = reactome;
		this.civic = civic;
		this.jax = jax;
		this.custom = custom;
	}
}
