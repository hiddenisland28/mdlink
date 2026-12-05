package com.mdlink;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

public class CliOptions {
    public boolean help;
    public boolean checkRemote;
    public boolean quiet;
    public String format = "text";
    public Path root;
    public List<String> files = new ArrayList<>();
}
