/*
 * Copyright (c) 2002-2026, City of Paris
 * All rights reserved.
 *
 * Redistribution and use in source and binary forms, with or without
 * modification, are permitted provided that the following conditions
 * are met:
 *
 *  1. Redistributions of source code must retain the above copyright notice
 *     and the following disclaimer.
 *
 *  2. Redistributions in binary form must reproduce the above copyright notice
 *     and the following disclaimer in the documentation and/or other materials
 *     provided with the distribution.
 *
 *  3. Neither the name of 'Mairie de Paris' nor 'Lutece' nor the names of its
 *     contributors may be used to endorse or promote products derived from
 *     this software without specific prior written permission.
 *
 * THIS SOFTWARE IS PROVIDED BY THE COPYRIGHT HOLDERS AND CONTRIBUTORS "AS IS"
 * AND ANY EXPRESS OR IMPLIED WARRANTIES, INCLUDING, BUT NOT LIMITED TO, THE
 * IMPLIED WARRANTIES OF MERCHANTABILITY AND FITNESS FOR A PARTICULAR PURPOSE
 * ARE DISCLAIMED. IN NO EVENT SHALL THE COPYRIGHT HOLDERS OR CONTRIBUTORS BE
 * LIABLE FOR ANY DIRECT, INDIRECT, INCIDENTAL, SPECIAL, EXEMPLARY, OR
 * CONSEQUENTIAL DAMAGES (INCLUDING, BUT NOT LIMITED TO, PROCUREMENT OF
 * SUBSTITUTE GOODS OR SERVICES; LOSS OF USE, DATA, OR PROFITS; OR BUSINESS
 * INTERRUPTION) HOWEVER CAUSED AND ON ANY THEORY OF LIABILITY, WHETHER IN
 * CONTRACT, STRICT LIABILITY, OR TORT (INCLUDING NEGLIGENCE OR OTHERWISE)
 * ARISING IN ANY WAY OUT OF THE USE OF THIS SOFTWARE, EVEN IF ADVISED OF THE
 * POSSIBILITY OF SUCH DAMAGE.
 *
 * License 1.0
 */
package fr.paris.lutece.plugins.attachmentrequest.util;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.util.ArrayList;
import java.util.Optional;

import org.junit.jupiter.api.Test;

import fr.paris.lutece.plugins.attachmentrequest.business.IdentityFormDTO;
import fr.paris.lutece.plugins.identitystore.v3.web.rs.dto.common.AttributeDto;
import fr.paris.lutece.plugins.identitystore.v3.web.rs.dto.common.IdentityDto;

/**
 * Conversion between the identity of the identity store and the form of the attachment request
 */
public class AttachmentRequestUtilsTest
{
    private static AttributeDto attribute( String strKey, String strValue, int nLevel )
    {
        AttributeDto attribute = new AttributeDto( );
        attribute.setKey( strKey );
        attribute.setValue( strValue );
        attribute.setCertificationLevel( nLevel );
        return attribute;
    }

    private static Optional<AttributeDto> find( IdentityDto identity, String strKey )
    {
        return identity.getAttributes( ).stream( ).filter( a -> a.getKey( ).equals( strKey ) ).findFirst( );
    }

    @Test
    public void testConvertToForm( )
    {
        IdentityDto identity = new IdentityDto( );
        identity.setAttributes( new ArrayList<>( ) );
        identity.getAttributes( ).add( attribute( "family_name", "Dupontel", 100 ) );
        identity.getAttributes( ).add( attribute( "first_name", "Jean", 100 ) );
        identity.getAttributes( ).add( attribute( "birthdate", "05/11/1974", 100 ) );
        identity.getAttributes( ).add( attribute( "birthcountry_code", "99100", 100 ) );

        IdentityFormDTO form = AttachmentRequestUtils.convertToIdentityFormDTO( identity );

        assertEquals( "Dupontel", form.getLastName( ) );
        assertEquals( "Jean", form.getFirstname( ) );
        assertEquals( "05/11/1974", form.getBirthdate( ) );
        assertEquals( "99100", form.getBirthcountryCode( ) );
        assertNull( form.getPreferredUsername( ) );
    }

    @Test
    public void testConvertWithoutIdentity( )
    {
        IdentityFormDTO form = AttachmentRequestUtils.convertToIdentityFormDTO( null );

        assertNull( form.getLastName( ), "no identity gives an empty form" );
    }

    @Test
    public void testUpdateIdentityChangesAndAddsAttributes( )
    {
        IdentityDto identity = new IdentityDto( );
        identity.setAttributes( new ArrayList<>( ) );
        identity.getAttributes( ).add( attribute( "first_name", "Jean", 100 ) );

        IdentityFormDTO form = new IdentityFormDTO( );
        form.setFirstname( "Paul" );
        form.setLastName( "Martin" );

        AttachmentRequestUtils.updateIdentityDto( identity, form );

        assertEquals( "Paul", find( identity, "first_name" ).orElseThrow( ).getValue( ) );
        AttributeDto added = find( identity, "family_name" ).orElseThrow( );
        assertEquals( "Martin", added.getValue( ) );
        assertEquals( 100, added.getCertificationLevel( ), "an added attribute is declared (level 100, certifier DEC)" );
        assertEquals( "DEC", added.getCertifier( ) );
    }
}
