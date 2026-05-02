package com.librario.service;

import com.librario.entity.Member;
import com.librario.entity.User;
import com.librario.exception.BadRequestException;
import com.librario.exception.ResourceNotFoundException;
import com.librario.repository.MemberRepository;
import com.librario.repository.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import java.time.LocalDate;
import java.util.List;

@Service
public class MemberService {

    @Autowired private MemberRepository memberRepository;
    @Autowired private UserRepository userRepository;

    public Member addMember(Long userId, String phone, String address,
                            Member.MembershipPlan plan, LocalDate expiryDate) {
        if (memberRepository.findByUserId(userId).isPresent())
            throw new BadRequestException("User is already a member");
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found: " + userId));
        Member member = new Member();
        member.setUser(user);
        member.setPhone(phone);
        member.setAddress(address);
        member.setPlan(plan != null ? plan : Member.MembershipPlan.STANDARD);
        member.setJoinDate(LocalDate.now());
        member.setExpiryDate(expiryDate != null ? expiryDate : LocalDate.now().plusYears(1));
        return memberRepository.save(member);
    }

    public Member updateMember(Long id, String phone, String address,
                               Member.MembershipPlan plan, LocalDate expiryDate,
                               Member.MemberStatus status) {
        Member member = getMemberById(id);
        if (phone != null) member.setPhone(phone);
        if (address != null) member.setAddress(address);
        if (plan != null) member.setPlan(plan);
        if (expiryDate != null) member.setExpiryDate(expiryDate);
        if (status != null) member.setStatus(status);
        return memberRepository.save(member);
    }

    public void deleteMember(Long id) { memberRepository.delete(getMemberById(id)); }

    public Member getMemberById(Long id) {
        return memberRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Member not found: " + id));
    }

    public Member getMemberByUserId(Long userId) {
        return memberRepository.findByUserId(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Member not found for user: " + userId));
    }

    public List<Member> getAllMembers() { return memberRepository.findAll(); }

    public List<Member> searchMembers(String name, String email) {
        return memberRepository.searchMembers(name, email);
    }
}