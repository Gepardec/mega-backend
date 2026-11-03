package com.gepardec.mega.hexagon.expense.adapter.outbound;

import com.gepardec.mega.hexagon.expense.domain.model.ExpenseEmployee;
import com.gepardec.mega.hexagon.user.domain.model.User;
import org.mapstruct.Mapper;
import org.mapstruct.MappingConstants;

@Mapper(componentModel = MappingConstants.ComponentModel.JAKARTA)
public interface ExpenseEmployeeSnapshotMapper {

    ExpenseEmployee toSnapshot(User user);
}
