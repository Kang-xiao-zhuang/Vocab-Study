package com.vocab.imports;

import com.vocab.entity.Root;
import com.vocab.entity.RootWord;
import com.vocab.mapper.RootMapper;
import com.vocab.mapper.RootWordMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.yaml.snakeyaml.Yaml;

import java.io.File;
import java.io.FileInputStream;
import java.io.InputStream;
import java.util.List;
import java.util.Map;

/**
 * One-off importer for the open-source ECDICT-style root dataset "engra"
 * (github.com/eslsoft/engra, MIT). Reads dict/roots/*.yml, flattens the recursive
 * `children` tree and loads root + root_word.
 *
 * Trigger by pointing it at the folder, then start the app once:
 *   engra.import.dir = D:/.../engra/dict/roots     (or env ENGRA_IMPORT_DIR)
 * It CLEARS root/root_word first, then re-imports. Leave the property empty to do nothing.
 */
@Component
@Order(1)
public class EngraImporter implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(EngraImporter.class);

    private final RootMapper rootMapper;
    private final RootWordMapper rootWordMapper;

    @Value("${engra.import.dir:}")
    private String dir;

    public EngraImporter(RootMapper rootMapper, RootWordMapper rootWordMapper) {
        this.rootMapper = rootMapper;
        this.rootWordMapper = rootWordMapper;
    }

    @Override
    public void run(String... args) {
        if (dir == null || dir.trim().isEmpty()) return;
        File folder = new File(dir.trim());
        File[] files = folder.listFiles((d, name) -> name.toLowerCase().endsWith(".yml") || name.toLowerCase().endsWith(".yaml"));
        if (files == null || files.length == 0) {
            log.warn("engra.import.dir set but no .yml files found in {}", folder.getAbsolutePath());
            return;
        }

        log.info("Importing engra roots from {} ({} files)...", folder.getAbsolutePath(), files.length);
        rootWordMapper.delete(null); // clear existing
        rootMapper.delete(null);

        Yaml yaml = new Yaml();
        int roots = 0, words = 0;
        for (File f : files) {
            try (InputStream in = new FileInputStream(f)) {
                Object loaded = yaml.load(in);
                if (!(loaded instanceof Map)) continue;
                Map<?, ?> m = (Map<?, ?>) loaded;
                String name = str(m.get("name"));
                if (name == null || name.isEmpty()) continue;
                Root r = new Root();
                r.setCode(name);
                r.setMeaning(clip(str(m.get("meaning")), 128));
                rootMapper.insert(r);
                roots++;
                words += insertChildren(m.get("children"), r.getId());
            } catch (Exception e) {
                log.warn("Skipped {}: {}", f.getName(), e.getMessage());
            }
        }
        log.info("engra import done: {} roots, {} words.", roots, words);
    }

    private int insertChildren(Object children, Long rootId) {
        int n = 0;
        if (!(children instanceof List)) return 0;
        for (Object c : (List<?>) children) {
            if (!(c instanceof Map)) continue;
            Map<?, ?> w = (Map<?, ?>) c;
            String term = str(w.get("name"));
            String meaning = str(w.get("meaning"));
            // keep only members that carry a meaning (skip bare structural nodes), but still recurse
            if (term != null && !term.isEmpty() && meaning != null && !meaning.isEmpty()) {
                RootWord rw = new RootWord();
                rw.setRootId(rootId);
                rw.setTerm(clip(term, 64));
                rw.setPhonetic(clip(str(w.get("phonetic")), 64));
                rw.setBreakdown(clip(str(w.get("mnemonic")), 255));
                rw.setMeaning(clip(meaning, 255));
                rootWordMapper.insert(rw);
                n++;
            }
            n += insertChildren(w.get("children"), rootId);
        }
        return n;
    }

    private String str(Object o) {
        return o == null ? null : o.toString().trim();
    }

    private String clip(String s, int max) {
        if (s == null) return null;
        return s.length() <= max ? s : s.substring(0, max);
    }
}
