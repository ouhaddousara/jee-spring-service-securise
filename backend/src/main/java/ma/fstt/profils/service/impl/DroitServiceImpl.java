package ma.fstt.profils.service.impl;

import java.util.List;
import ma.fstt.profils.repository.DroitRepository;
import ma.fstt.profils.service.DroitService;
import ma.fstt.profils.service.Mappers;
import ma.fstt.profils.service.dto.DroitDto;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class DroitServiceImpl implements DroitService {

    private final DroitRepository droits;

    @Autowired
    public DroitServiceImpl(DroitRepository droits) {
        this.droits = droits;
    }

    @Override
    public List<DroitDto> lister() {
        return droits.findAllByOrderByCodeAsc().stream().map(Mappers::versDto).toList();
    }
}
