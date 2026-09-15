import React, {useEffect, useState} from 'react'
import { listSessions } from '../services/SessionService'
import Table from 'react-bootstrap/Table'; 

const ListSessionsComponent = () => {
    const [sessions, setSessions] = useState([])

    useEffect(() => {
            listSessions().then((response) => {
                setSessions(response.data);
            }).catch(error => {
                console.error(error);
            })
        }, [])
    
        const [expandedRowId, setExpandedRowId] = useState(null);
        
        const toggleSection = (id) => {
            setExpandedRowId(expandedRowId === id ? null : id);
        };

    return (
    <section className='container'>
        <h2></h2>
        <Table hover className='table table-striped table-bordered'>
            <thead>
                <tr>
                    <th>Session ID #</th>
                    <th>FK Track ID</th>
                </tr>
            </thead>
            <tbody>
                {
                    sessions.map(session => (
                        <React.Fragment key = {session.sessionId}>
                            <tr>
                                <td>{session.sessionId}</td>
                                <td>{session.trackDayIdFK}</td>
                            </tr>
                        </React.Fragment>
                ))}
            </tbody>
        </Table>
    </section>
  )
}

export default ListSessionsComponent