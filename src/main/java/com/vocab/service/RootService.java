package com.vocab.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.vocab.dto.RootDetailDto;
import com.vocab.dto.RootDto;
import com.vocab.entity.Affix;
import com.vocab.entity.Root;
import com.vocab.entity.RootWord;
import com.vocab.mapper.AffixMapper;
import com.vocab.mapper.RootMapper;
import com.vocab.mapper.RootWordMapper;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.ArrayList;
import java.util.List;

/** Read-only access to the shared root/affix reference data. */
@Service
public class RootService {

    private final RootMapper rootMapper;
    private final RootWordMapper rootWordMapper;
    private final AffixMapper affixMapper;

    public RootService(RootMapper rootMapper, RootWordMapper rootWordMapper, AffixMapper affixMapper) {
        this.rootMapper = rootMapper;
        this.rootWordMapper = rootWordMapper;
        this.affixMapper = affixMapper;
    }

    /** All prefixes/suffixes (prefixes first, via seed id order). */
    public List<Affix> findAffixes() {
        return affixMapper.selectList(new LambdaQueryWrapper<Affix>().orderByAsc(Affix::getId));
    }

    public Affix findAffix(Long id) {
        Affix a = affixMapper.selectById(id);
        if (a == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Affix not found: " + id);
        }
        return a;
    }

    public List<RootDto> findAll() {
        List<Root> roots = rootMapper.selectList(new LambdaQueryWrapper<Root>().orderByAsc(Root::getId));
        List<RootDto> out = new ArrayList<>();
        for (Root r : roots) {
            long n = rootWordMapper.selectCount(new LambdaQueryWrapper<RootWord>().eq(RootWord::getRootId, r.getId()));
            out.add(new RootDto(r, n));
        }
        return out;
    }

    public RootDetailDto findOne(Long id) {
        Root r = rootMapper.selectById(id);
        if (r == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Root not found: " + id);
        }
        List<RootWord> words = rootWordMapper.selectList(new LambdaQueryWrapper<RootWord>()
                .eq(RootWord::getRootId, id).orderByAsc(RootWord::getId));
        return new RootDetailDto(r, words);
    }
}
