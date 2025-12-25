package com.example.supervise.common.data;

public class Report extends Data {
    private String name;
    private String OS;
    private double load;
    private int    cpus;
    private String cpuUsage;
    private String diskStorage;
    private String memory;
    private String memoryUsage;

    public Report() {
    }

    public String getCpuUsage() {
        return cpuUsage;
    }
    public void setCpuUsage(String cpuUsage) {
        this.cpuUsage = cpuUsage;
    }
    public String getDiskStorage() {
        return diskStorage;
    }
    public void setDiskStorage(String diskStorage) {
        this.diskStorage = diskStorage;
    }
    public String getMemory() {
        return memory;
    }
    public void setMemory(String memory) {
        this.memory = memory;
    }
    public String getMemoryUsage() {
        return memoryUsage;
    }

    public void setMemoryUsage(String memoryUsage) {
        this.memoryUsage = memoryUsage;
    }
    public String getOS() {
        return OS;
    }

    public void setOS(String OS) {
        this.OS = OS;
    }
    public double getLoad() {
        return load;
    }
    

    public void setLoad(double load) {
        this.load = load;
    }
    

    public int getCpus() {
        return cpus;
    }
    

    public void setCpus(int cpus) {
        this.cpus = cpus;
    }
    

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }
    
    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        
        Report report = (Report) o;
        
        if (Double.compare(report.load, load) != 0) return false;
        if (cpus != report.cpus) return false;
        if (name != null ? !name.equals(report.name) : report.name != null) return false;
        return OS != null ? OS.equals(report.OS) : report.OS == null;
    }
    
    @Override
    public int hashCode() {
        int result;
        long temp;
        result = name != null ? name.hashCode() : 0;
        result = 31 * result + (OS != null ? OS.hashCode() : 0);
        temp = Double.doubleToLongBits(load);
        result = 31 * result + (int) (temp ^ (temp >>> 32));
        result = 31 * result + cpus;
        return result;
    }
}
